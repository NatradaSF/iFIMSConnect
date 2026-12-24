package sf.sfis.ifimsconnect.service;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

/** Oracle integration tests: enable with -Dpermit.oracle.tests=true.
 * Uses the configured datasource. All Permit writes roll back; only Permit ownership may change on AFTTAB.
 * Does not start the application, its consumers or background jobs.
 */
@EnabledIfSystemProperty(named="permit.oracle.tests", matches="true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NormalizedPermitStoreTest {
    JdbcTemplate jdbc; NormalizedPermitStore store; DataSourceTransactionManager manager;
    TransactionStatus transaction; Map<String,Object> flight,beforeFlight;
    String run,number; LocalDateTime scheduled; LocalDate localDate;
    static final DateTimeFormatter AFT=DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    static Map<String,Object> map(Object... args){
        var m=new LinkedHashMap<String,Object>();for(int i=0;i<args.length;i+=2)m.put((String)args[i],args[i+1]);return m;
    }
    static String text(Object v){return NormalizedPermitStore.text(v);}
    String key(String label){return UUID.nameUUIDFromBytes((run+label).getBytes(StandardCharsets.UTF_8)).toString();}
    String permit(String label){return run+"-"+label;}
    @BeforeAll void connect(){
        var env=new StandardEnvironment();ConfigDataEnvironmentPostProcessor.applyTo(env);
        String url=env.getRequiredProperty("spring.datasource.url");
        assertTrue(url.startsWith("jdbc:oracle:"),"Oracle is required");
        var ds=new DriverManagerDataSource(url,env.getRequiredProperty("spring.datasource.username"),env.getRequiredProperty("spring.datasource.password"));
        jdbc=new JdbcTemplate(ds);jdbc.setQueryTimeout(60);
        manager=new DataSourceTransactionManager(ds);store=new NormalizedPermitStore(jdbc);
        var candidates=jdbc.queryForList("""
            select URNO,FLNO,FLTN,ALC2,ALC3,ADID,HOPO,ORG3,DES3,SIBT,SOBT,REGN,ACT5,MTOW
            from FIDS_AFTTAB where HOPO='BKK' and ADID='D' and ORG3='BKK'
              and DES3 not in ('BKK','DMK','HKT','CNX','HDY','CEI') and length(trim(DES3))=3
              and trim(REGN) is not null and trim(ACT5) is not null and trim(ALC2) is not null
              and trim(FLTN) is not null and regexp_like(trim(SOBT),'^[0-9]{14}$')
              and (FTYP is null or FTYP not in ('X','N')) and rownum<=50
            """);
        for(var row:candidates)try{scheduled=LocalDateTime.parse(text(row.get("SOBT")),AFT);flight=row;break;}catch(DateTimeException ignored){}
        assertNotNull(flight,"Oracle test database needs a registered BKK departure");
        localDate=scheduled.plusHours(7).toLocalDate();number=text(flight.get("ALC2"))+text(flight.get("FLTN"));
    }
    @BeforeEach void begin(){
        run="OT"+UUID.randomUUID().toString().replace("-","").substring(0,14);
        transaction=manager.getTransaction(new DefaultTransactionDefinition());
        beforeFlight=jdbc.queryForMap("select * from FIDS_AFTTAB where URNO=?",flight.get("URNO"));
    }
    @AfterEach void rollback(){
        if(transaction==null)return;
        try {
            var after=jdbc.queryForMap("select * from FIDS_AFTTAB where URNO=?",flight.get("URNO"));
            var expected=new LinkedHashMap<>(beforeFlight);
            expected.remove("ID_PERMIT_OPERATION");
            after.remove("ID_PERMIT_OPERATION");
            assertEquals(expected,after);
        } finally { manager.rollback(transaction); }
        assertEquals(beforeFlight,jdbc.queryForMap("select * from FIDS_AFTTAB where URNO=?",flight.get("URNO")));
        assertEquals(0,jdbc.queryForObject("select count(*) from FIDS_PERMIT where PERMIT_NUMBER like ?",Integer.class,run+"%"),"Test data must roll back");
    }
    Map<String,Object> route(){
        return map("depAirportCodeIata","BKK","arrAirportCodeIata",text(flight.get("DES3")),
            "depTime",scheduled.format(DateTimeFormatter.ofPattern("HHmm")),"arrTime",scheduled.plusHours(2).format(DateTimeFormatter.ofPattern("HHmm")),
            "depNextDay",0,"arrNextDay",0);
    }
    String midnightInBangkok(LocalDate date){
        return date.atStartOfDay().minusHours(7).toInstant(ZoneOffset.UTC).toString();
    }
    Map<String,Object> operation(String label){
        return map("id",key(label),"flightNumber",number,"validFrom",midnightInBangkok(localDate),"validTo",midnightInBangkok(localDate),
            "daysOfOperation","1234567","active",true,"routes",List.of(route()));
    }
    Map<String,Object> aircraft(String label,String operation){
        return map("id",key(label),"operationId",operation,"registration",text(flight.get("REGN")),"aircraftIcao",text(flight.get("ACT5")),"mtow","227930");
    }
    Map<String,Object> document(String category){
        var doc=map("permitNumber",permit(category),"operationCategory",category,"dataSource","USR","hopo","BKK",
            "operations",category.equals("B")?List.of():List.of(operation("op-1")),
            "aircraft",List.of(aircraft("ac-1",category.equals("S")?key("op-1"):"")),"locations",List.of());
        if(category.equals("N")){var op=NormalizedPermitStore.rows(doc.get("operations")).get(0);op.put("flightNumber","");doc.put("operations",List.of(op));}
        return doc;
    }
    Map<String,Object> save(Map<String,Object> doc,String source){
        var saved=store.save(doc,source,source.equals("FPOS")?"FPOS":"ORACLE_TEST");store.reconcileSaved(saved,source.equals("FPOS")?"FPOS":"ORACLE_TEST");return saved;
    }
    List<Map<String,Object>> links(Map<String,Object> doc){
        return jdbc.queryForList("""
            select a.urno,o.id id_operation,ac.id id_aircraft,ac.mtow
            from FIDS_AFTTAB a join FIDS_PERMIT_OPERATION o on o.id=a.id_permit_operation
            left join FIDS_PERMIT_AIRCRAFT ac on ac.id_permit=o.id_permit and ac.active_flag='Y'
              and (ac.id_operation=o.id or ac.id_operation is null)
              and (ac.regn is null or upper(replace(trim(a.regn),'-'))=upper(trim(ac.regn)))
              and (ac.aircraft_icao is null or upper(trim(ac.aircraft_icao))=upper(trim(a.act5)))
            where o.id_permit=? order by a.urno
            """,doc.get("id"));
    }
    void containsFixture(List<Map<String,Object>> matches){
        assertTrue(matches.stream().anyMatch(f->text(f.get("flightId")).equals(text(flight.get("URNO")))),"Real flight must match");
    }
    @Test void seasonBelongsToHeaderAndUsesBangkokCalendar(){
        var doc=document("S");
        var op=operation("op-1");
        op.put("validFrom","2026-10-24T17:00:00Z");
        op.put("validTo","2027-03-26T17:00:00Z");
        doc.put("operations",List.of(op));
        var saved=save(doc,"USR");
        assertEquals("NW2026",saved.get("season"));
        assertFalse(NormalizedPermitStore.rows(saved.get("operations")).get(0).containsKey("season"));
        op.put("validFrom","2026-10-23T17:00:00Z");
        doc.put("operations",List.of(op));
        assertThrows(IllegalArgumentException.class,()->save(doc,"USR"));
    }

    @Test void mixedPeriodsAndWrongFposSeasonAreRejected(){
        var doc=document("S");
        var first=operation("op-1");
        var second=operation("op-2");
        for(String field:List.of("validFrom","validTo")){
            first.put(field,"2026-10-24");
            second.put(field,"2026-10-25");
        }
        doc.put("operations",List.of(first,second));
        doc.put("aircraft",List.of(aircraft("ac-1",key("op-1")),aircraft("ac-2",key("op-2"))));
        assertThrows(IllegalArgumentException.class,()->save(doc,"USR"));
        doc.put("operations",List.of(first));
        doc.put("season","NW2026");
        assertThrows(IllegalArgumentException.class,()->save(doc,"FPOS"));
    }

    @Test void scheduledKeepsSeparateOperationsAndAllUrnosWithoutChangingAfttab(){
        var doc=document("S");var other=operation("op-2");other.put("flightNumber","ZZ99999");
        doc.put("operations",List.of(operation("op-1"),other));
        doc.put("aircraft",List.of(aircraft("ac-1",key("op-1")),aircraft("ac-2",key("op-2"))));
        var preview=store.search(doc,NormalizedPermitStore.rows(doc.get("operations")).get(0),"BKK");containsFixture(preview);
        var saved=save(doc,"USR");assertEquals(2,NormalizedPermitStore.rows(saved.get("operations")).size());
        assertEquals(preview.size(),links(saved).size());assertTrue(links(saved).stream().allMatch(l->"227930".equals(text(l.get("MTOW")))));
        var previous=links(saved);save(saved,"USR");assertEquals(previous,links(saved));
    }
    @Test void nonScheduledRequiresRegistrationButCanMatchWithoutAircraftType(){
        var doc=document("N");
        var op=NormalizedPermitStore.rows(doc.get("operations")).get(0);
        var ac=aircraft("ac-1","");
        doc.put("aircraft",List.of(ac));
        ac.put("registration"," - ");
        assertThrows(IllegalArgumentException.class,()->store.search(doc,op,"BKK"));
        assertThrows(IllegalArgumentException.class,()->save(doc,"USR"));
        ac.put("registration",text(flight.get("REGN")));
        ac.put("aircraftIcao","ZZZZ");
        assertTrue(store.search(doc,op,"BKK").isEmpty());
        ac.put("aircraftIcao","");
        containsFixture(store.search(doc,op,"BKK"));
        var saved=save(doc,"USR");
        assertTrue(text(NormalizedPermitStore.rows(saved.get("aircraft")).get(0).get("aircraftIcao")).isEmpty());
        assertEquals(key("op-1"),jdbc.queryForObject("select ID_PERMIT_OPERATION from FIDS_AFTTAB where URNO=?",String.class,flight.get("URNO")));
    }

    @Test void nonScheduledFindsFlightsByAircraftRouteAndDopWithoutFlightNumber(){
        var doc=document("N");var op=NormalizedPermitStore.rows(doc.get("operations")).get(0);
        var preview=store.search(doc,op,"BKK");containsFixture(preview);var saved=save(doc,"USR");assertEquals(preview.size(),links(saved).size());
        assertTrue(links(saved).stream().allMatch(l->key("ac-1").equals(text(l.get("ID_AIRCRAFT")))));
        op.put("daysOfOperation",dop(localDate));assertTrue(store.search(doc,op,"BKK").isEmpty());
        op.put("daysOfOperation","1234567");var wrong=route();wrong.put("arrAirportCodeIata","ZZZ");op.put("routes",List.of(wrong));
        assertTrue(store.search(doc,op,"BKK").isEmpty());
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"USR","FPOS"})
    void blockStoresAircraftAndUncodedLocationsWithoutFlights(String source){
        var doc=document("B");doc.put("referencePermitNumber","REF-1|REF-2");doc.put("validFrom",localDate.toString());doc.put("validTo",localDate.plusDays(30).toString());
        var aircraft=NormalizedPermitStore.rows(doc.get("aircraft"));
        aircraft.get(0).put("registration","HS-ABC");
        doc.put("aircraft",aircraft);
        doc.put("locations",List.of(map("name","Oracle rollback test site","latitude","13-46-00.00-N","longitude","102-19-00.00-E")));
        doc.put("dataSource",source);
        doc.put("requestType","New");
        var saved=save(doc,source);assertEquals("Oracle rollback test site",NormalizedPermitStore.rows(saved.get("locations")).get(0).get("name"));
        assertEquals("FPOS".equals(source)?"New":null,saved.get("requestType"));
        assertTrue(links(saved).isEmpty());
        assertEquals("REF-1|REF-2",saved.get("referencePermitNumber"));
        assertEquals("HSABC",jdbc.queryForObject("select REGN from FIDS_PERMIT_AIRCRAFT where ID_PERMIT=?",String.class,saved.get("id")));
        assertFalse(text(saved.get("season")).isBlank());
        String oid=jdbc.queryForObject("select ID from FIDS_PERMIT_OPERATION where ID_PERMIT=? and FLIGHT_NUMBER is null and DAY_OF_OPERATION is null",String.class,saved.get("id"));
        saved.put("referencePermitNumber","REF-3");saved.put("validTo",localDate.plusDays(40).toString());
        var edited=save(saved,source);
        assertEquals(oid,jdbc.queryForObject("select ID from FIDS_PERMIT_OPERATION where ID_PERMIT=?",String.class,saved.get("id")));
        assertEquals("REF-3",edited.get("referencePermitNumber"));
        assertEquals(localDate.plusDays(40)+"T00:00:00Z",edited.get("validTo"));
        assertEquals(0,jdbc.queryForObject("select count(*) from FIDS_PERMIT_ROUTE where ID_OPERATION=?",Integer.class,oid));
    }
    Map<String,Object> fpos(String label){
        var doc=document("S");doc.put("permitNumber",permit(label));doc.put("dataSource","FPOS");
        var op=operation("op-"+label);op.put("externalId",key("external-"+label));op.put("validFrom",scheduled.toLocalDate().toString());
        op.put("validTo",scheduled.toLocalDate().toString());doc.put("operations",List.of(op));
        doc.put("aircraft",List.of(aircraft("ac-"+label,key("op-"+label))));return doc;
    }
    @Test void fposRepeatedImportIsIdempotentAndPreservesReferenceActions(){
        var doc=fpos("REPEAT");var op=NormalizedPermitStore.rows(doc.get("operations")).get(0);
        op.put("referenceFlightId",key("missing-old"));op.put("refAction","R");doc.put("operations",List.of(op));
        var first=save(doc,"FPOS");var second=save(doc,"FPOS");assertEquals(first.get("id"),second.get("id"));
        assertEquals(1,NormalizedPermitStore.rows(second.get("operations")).size());
        assertEquals(key("missing-old"),NormalizedPermitStore.rows(second.get("operations")).get(0).get("referenceFlightId"));
        assertFalse(links(second).isEmpty());
    }
    @Test void crossPermitChildIdCannotBeReassigned(){
        var saved=save(document("S"),"USR");var other=document("S");other.put("permitNumber",permit("OTHER"));
        assertThrows(IllegalArgumentException.class,()->save(other,"USR"));
        assertEquals(saved.get("id"),jdbc.queryForObject("select ID_PERMIT from FIDS_PERMIT_OPERATION where ID=?",String.class,key("op-1")));
    }
    @Test void newlyReceivedFlightUsesLatestMatchAndClearsWhenItNoLongerMatches(){
        var saved=save(document("S"),"USR");
        var urno=new java.math.BigDecimal(text(flight.get("URNO")));
        jdbc.update("update FIDS_AFTTAB set ID_PERMIT_OPERATION=null where URNO=?",urno);
        store.reconcileUrno(urno);
        assertEquals(key("op-1"),jdbc.queryForObject("select ID_PERMIT_OPERATION from FIDS_AFTTAB where URNO=?",String.class,urno));
        jdbc.update("update FIDS_PERMIT_ROUTE set DEP_AIRPORT_CODE_IATA='ZZZ' where ID_PERMIT=?",saved.get("id"));
        store.reconcileUrno(urno);
        assertNull(jdbc.queryForObject("select ID_PERMIT_OPERATION from FIDS_AFTTAB where URNO=?",String.class,urno));
    }
    @Test void cancellingRetainsThePermitAndOperationRecords(){
        var saved=save(document("S"),"USR");store.cancel(text(saved.get("id")));
        assertEquals("C",jdbc.queryForObject("select PERMIT_STATUS from FIDS_PERMIT where ID=?",String.class,saved.get("id")));
        assertEquals("N",jdbc.queryForObject("select ACTIVE_FLAG from FIDS_PERMIT_OPERATION where ID=?",String.class,key("op-1")));
    }
    @Test void aircraftMtowUpdateAndClearDoNotOverwriteAfttab(){
        var saved=save(document("S"),"USR");var aircraft=NormalizedPermitStore.rows(saved.get("aircraft"));
        aircraft.get(0).put("mtow","230000");saved.put("aircraft",aircraft);save(saved,"USR");
        assertFalse(links(saved).isEmpty());
        assertTrue(links(saved).stream().allMatch(l->"230000".equals(text(l.get("MTOW")))));
        aircraft.get(0).put("mtow","");saved.put("aircraft",aircraft);save(saved,"USR");
        assertFalse(links(saved).isEmpty());assertTrue(links(saved).stream().allMatch(l->l.get("MTOW")==null));
    }
    String dop(LocalDate date){var days="-------".toCharArray();int day=date.getDayOfWeek().getValue();days[day-1]=(char)('0'+day);return new String(days);}
    @Test void utcWindowsHonorMidnightInBangkokAndMidnightUtc(){
        var doc=document("S");var op=NormalizedPermitStore.rows(doc.get("operations")).get(0);
        op.put("daysOfOperation",dop(localDate.minusDays(1)));containsFixture(store.search(doc,op,"BKK"));
        doc.put("dataSource","FPOS");op.put("validFrom",scheduled.toLocalDate().toString());
        op.put("validTo",scheduled.toLocalDate().toString());op.put("daysOfOperation",dop(scheduled.toLocalDate()));containsFixture(store.search(doc,op,"BKK"));
        op.put("daysOfOperation",dop(scheduled.toLocalDate().plusDays(1)));assertTrue(store.search(doc,op,"BKK").isEmpty());
    }
    @Test void referenceRevisionSupersedesOnlyTheExplicitlyRelatedPermit(){
        var old=save(fpos("OLD"),"FPOS");var unrelatedDoc=fpos("UNRELATED");
        var unrelatedOps=NormalizedPermitStore.rows(unrelatedDoc.get("operations"));unrelatedOps.get(0).put("externalId",key("external-OLD"));unrelatedDoc.put("operations",unrelatedOps);
        var unrelated=save(unrelatedDoc,"FPOS");var next=fpos("NEW");var ops=NormalizedPermitStore.rows(next.get("operations"));
        ops.get(0).put("referenceFlightId",key("external-OLD"));ops.get(0).put("referencePermitNumber",permit("OLD"));ops.get(0).put("refAction","R");next.put("operations",ops);
        var saved=save(next,"FPOS");
        assertEquals("N",jdbc.queryForObject("select ACTIVE_FLAG from FIDS_PERMIT_OPERATION where ID=?",String.class,key("op-OLD")));
        assertEquals("Y",jdbc.queryForObject("select ACTIVE_FLAG from FIDS_PERMIT_OPERATION where ID=?",String.class,key("op-UNRELATED")));
        assertTrue(links(old).isEmpty());assertTrue(links(unrelated).isEmpty());assertFalse(links(saved).isEmpty());
    }
}

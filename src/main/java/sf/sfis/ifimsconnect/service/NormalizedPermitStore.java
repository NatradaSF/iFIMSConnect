package sf.sfis.ifimsconnect.service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Structured permit persistence shared in behavior by Manual and FPOS. Never stores source JSON. */
@Service
public class NormalizedPermitStore {
    private final JdbcTemplate jdbc;
    private static final DateTimeFormatter AFT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    public NormalizedPermitStore(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public static String text(Object value) { return value == null ? "" : value.toString().trim(); }
    public static String upper(Object value) { return text(value).toUpperCase(Locale.ROOT); }
    public static String registration(Object value) { return upper(value).replace("-", "").trim(); }
    @SuppressWarnings("unchecked")
    public static List<Map<String,Object>> rows(Object value) {
        if (!(value instanceof List<?> list)) return new ArrayList<>();
        return list.stream().map(item -> new LinkedHashMap<>((Map<String,Object>) item)).collect(Collectors.toCollection(ArrayList::new));
    }
    private static LocalDate date(Object value) {
        String v=text(value); return v.isEmpty() ? null : LocalDate.parse(v.substring(0,10));
    }
    // VALID_FROM and VALID_TO are the UTC starts of the first and last operating days.
    private static LocalDateTime utcStart(Object value) {
        String v=text(value);
        if(v.isEmpty())return null;
        if(v.length()==10)return LocalDate.parse(v).atStartOfDay();
        return LocalDateTime.ofInstant(Instant.parse(v),ZoneOffset.UTC);
    }
    private static String utcValue(Object value) {
        if(value==null)return "";
        LocalDateTime instant=value instanceof Timestamp ts?ts.toLocalDateTime():
            value instanceof LocalDateTime dt?dt:date(value).atStartOfDay();
        return instant.toInstant(ZoneOffset.UTC).toString();
    }
    private static int day(Object value) { return text(value).isEmpty()?0:Integer.parseInt(value.toString()); }
    private static Object sql(Object value) {
        if (value instanceof LocalDate d) return java.sql.Date.valueOf(d);
        if (value instanceof LocalDateTime d) return Timestamp.valueOf(d);
        return value instanceof String s && s.isEmpty()?null:value;
    }
    private static String id(Map<String,Object> row) {
        if (text(row.get("id")).isEmpty()) row.put("id",UUID.randomUUID().toString());
        return text(row.get("id"));
    }
    private Map<String,Object> one(String query,Object... args) {
        var values=jdbc.queryForList(query,args); return values.isEmpty()?null:values.get(0);
    }
    private static Map<String,Object> fields(Object... pairs) {
        var result=new LinkedHashMap<String,Object>();
        for(int i=0;i<pairs.length;i+=2) result.put((String)pairs[i],sql(pairs[i+1]));
        return result;
    }
    private void upsert(String table,String id,Map<String,Object> fields) {
        int count=jdbc.update("update "+table+" set "+fields.keySet().stream().map(k->k+"=?").collect(Collectors.joining(","))+" where ID=?",
            java.util.stream.Stream.concat(fields.values().stream(),java.util.stream.Stream.of(id)).toArray());
        if(count==0) {
            fields=new LinkedHashMap<>(fields); fields.put("ID",id);
            jdbc.update("insert into "+table+" ("+String.join(",",fields.keySet())+") values ("+
                fields.keySet().stream().map(k->"?").collect(Collectors.joining(","))+")",fields.values().toArray());
        }
    }
    private void owns(String table,String id,String parent) {
        var old=one("select ID_PERMIT from "+table+" where ID=?",id);
        if(old!=null && !parent.equals(text(old.get("ID_PERMIT")))) throw new IllegalArgumentException("Child belongs to another permit");
    }
    private static boolean active(Map<String,Object> row) {
        return !"C".equals(upper(row.get("refAction"))) && !Boolean.FALSE.equals(row.get("active"));
    }
    private void validate(Map<String,Object> doc) {
        if(text(doc.get("permitNumber")).isEmpty()) throw new IllegalArgumentException("Permit number is required");
        if(text(doc.get("permitNumber")).length()>32) throw new IllegalArgumentException("Permit number exceeds 32 characters");
        String category=upper(doc.get("operationCategory"));
        if(!Set.of("S","N","B").contains(category)) throw new IllegalArgumentException("Invalid operation category");
        var aircraft=rows(doc.get("aircraft"));
        if(category.equals("B")) {
            if(date(doc.get("validFrom"))==null || date(doc.get("validTo"))==null || date(doc.get("validTo")).isBefore(date(doc.get("validFrom"))))
                throw new IllegalArgumentException("Invalid Block validity dates");
            if(aircraft.isEmpty() || rows(doc.get("locations")).isEmpty()) throw new IllegalArgumentException("Block requires aircraft and locations");
        } else {
            var operations=rows(doc.get("operations"));
            if(operations.isEmpty()) throw new IllegalArgumentException("At least one operation is required");
            for(var op:operations) {
                if(!active(op)) continue;
                if(date(op.get("validFrom"))==null || date(op.get("validTo"))==null || date(op.get("validTo")).isBefore(date(op.get("validFrom"))))
                    throw new IllegalArgumentException("Invalid operation dates");
                String dop=text(op.get("daysOfOperation")).replace('.','-');
                if(!dop.matches("[1-][2-][3-][4-][5-][6-][7-]") || dop.equals("-------")) throw new IllegalArgumentException("Select DOP");
                op.put("daysOfOperation",dop);
                if(category.equals("S") && text(op.get("flightNumber")).isEmpty()) throw new IllegalArgumentException("Scheduled requires Flight Number");
                if(category.equals("S") && (aircraft.stream().noneMatch(a->text(a.get("operationId")).equals(text(op.get("id"))))
                    || aircraft.stream().anyMatch(a->text(a.get("operationId")).equals(text(op.get("id")))&&text(a.get("aircraftIcao")).isEmpty())))
                    throw new IllegalArgumentException("Scheduled requires Aircraft ICAO for each operation");
                if(rows(op.get("routes")).isEmpty()) throw new IllegalArgumentException("Operation requires routes");
                for(var route:rows(op.get("routes")))validateRoute(route,"FPOS".equals(doc.get("dataSource")));
            }
            doc.put("operations",operations);
        }
        boolean needsAircraft=category.equals("B")||rows(doc.get("operations")).stream().anyMatch(NormalizedPermitStore::active);
        for(var a:aircraft) {
            if(text(a.get("mtow")).length()>10)throw new IllegalArgumentException("Aircraft MTOW exceeds 10 characters");
            if(needsAircraft&&!category.equals("S") && registration(a.get("registration")).isEmpty()) throw new IllegalArgumentException("Registration is required");
        }
        if(needsAircraft&&category.equals("N") && aircraft.isEmpty()) throw new IllegalArgumentException("Registration is required");
    }

    @Transactional
    public Map<String,Object> save(Map<String,Object> input,String source,String actor) {
        var doc=new LinkedHashMap<>(input); doc.put("dataSource",source); validate(doc);
        String category=upper(doc.get("operationCategory"));
        Map<String,Object> previous=null;
        if(!text(doc.get("id")).isEmpty()) {
            previous=one("select * from FIDS_PERMIT where ID=? for update",text(doc.get("id")));
            if(previous==null) throw new IllegalArgumentException("Permit not found");
            if(!category.equals(text(previous.get("OPERATION_CATEGORY"))))throw new IllegalArgumentException("Permit category cannot change");
            if(!source.equals(text(previous.get("DATA_SOURCE")))) throw new IllegalArgumentException("Permit source cannot change");
        } else if(source.equals("FPOS")) {
            previous=one("select * from FIDS_PERMIT where DATA_SOURCE='FPOS' and PERMIT_NUMBER=? and OPERATION_CATEGORY=? "+
                "order by ID",text(doc.get("permitNumber")),category);
            if(previous!=null) doc.put("id",previous.get("ID"));
        }
        String parent=id(doc);
        var now=LocalDateTime.now(ZoneOffset.UTC);
        var header=fields("PERMIT_NUMBER",text(doc.get("permitNumber")),"OPERATION_CATEGORY",category,
            "DATA_SOURCE",source,"ID_HOPO",text(doc.get("hopo")),
            "REQUEST_DATE",date(doc.get("requestDate")),
            "APPROVE_DATE",date(doc.get("approvalDate")),"REQUEST_TYPE","FPOS".equals(source) ? text(doc.get("requestType")) : null,
            "PURPOSE_OF_FLIGHT",text(doc.get("purposeOfFlight")),
            "PERMIT_REMARK",text(doc.get("permitRemark")),
            "OBLIGATION_REMARK",text(doc.get("obligationRemark")),"USER_REMARK",text(doc.get("userRemark")),
            "UPDATED_USER",actor,"UPDATED_DATE",now);
        if(previous==null) { header.put("CREATED_USER",actor); header.put("CREATED_DATE",Timestamp.valueOf(now)); }
        if(source.equals("FPOS")&&!input.containsKey("userRemark"))header.remove("USER_REMARK");
        if(input.containsKey("dateTimeGroupName"))header.put("DATE_TIME_GROUP_NAME",sql(text(input.get("dateTimeGroupName"))));
        String season=resolvePermitSeason(doc,source.equals("FPOS"));
        if(season!=null) {
            // Partial revisions and merges can retain operations from the existing permit.
            if(previous!=null&&!season.equals(text(previous.get("SEASON"))))
                throw new IllegalArgumentException("All operations must belong to the same Season as the existing permit.");
            header.put("SEASON",season);
        }
        header.put("PERMIT_STATUS",category.equals("B")?sql(text(doc.getOrDefault("permitStatus","A"))):rows(doc.get("operations")).stream().anyMatch(NormalizedPermitStore::active)?"A":"C");
        upsert("FIDS_PERMIT",parent,header);
        var operations=rows(doc.get("operations"));
        if(category.equals("B")) {
            // Block has one period and no flight, route or DOP.
            operations=List.of();
            var existing=jdbc.queryForList("select ID from FIDS_PERMIT_OPERATION where ID_PERMIT=?",parent);
            if(existing.size()>1)throw new IllegalStateException("Multiple Block operations");
            String oid=existing.isEmpty()?UUID.randomUUID().toString():text(existing.get(0).get("ID"));
            upsert("FIDS_PERMIT_OPERATION",oid,fields("ID_PERMIT",parent,"VALID_FROM",utcStart(doc.get("validFrom")),
                "VALID_TO",utcStart(doc.get("validTo")),"REF_PERMIT_NUMBER",text(doc.get("referencePermitNumber")),
                "ACTIVE_FLAG","C".equals(header.get("PERMIT_STATUS"))?"N":"Y",
                "REF_ACTION","C".equals(header.get("PERMIT_STATUS"))?"C":"A"));
        }
        for(var op:operations) {
            normalizeFlightNumber(op);
            String external=text(op.get("externalId"));
            if(text(op.get("id")).isEmpty() && !external.isEmpty()) {
                var old=one("select ID from FIDS_PERMIT_OPERATION where ID_PERMIT=? and FPOS_FLIGHT_ID=?",parent,external);
                if(old!=null) op.put("id",old.get("ID"));
            }
            String oid=id(op); owns("FIDS_PERMIT_OPERATION",oid,parent);
            if(!text(op.get("referenceFlightId")).isEmpty() && !text(op.get("referenceFlightId")).equals(external))
                supersede("FIDS_PERMIT_OPERATION","FPOS_FLIGHT_ID",text(op.get("referenceFlightId")),referenceParents(doc,parent,text(op.get("referencePermitNumber"))));
            upsert("FIDS_PERMIT_OPERATION",oid,fields("ID_PERMIT",parent,"FPOS_FLIGHT_ID",external,
                "FLIGHT_NUMBER",upper(op.get("flightNumber")),"CARRIER_IATA",upper(op.get("carrierIata")),"CARRIER_ICAO",upper(op.get("carrierIcao")),
                "VALID_FROM",utcStart(op.get("validFrom")),"VALID_TO",utcStart(op.get("validTo")),"DAY_OF_OPERATION",text(op.get("daysOfOperation")),
                "REF_PERMIT_NUMBER",text(op.get("referencePermitNumber")),
                "REF_ACTION",text(op.get("refAction")),"REF_FLIGHT_ID",text(op.get("referenceFlightId")),
                "ACTIVE_FLAG",active(op)?"Y":"N"));
            var routes=rows(op.get("routes")); int sequence=0; var retained=new ArrayList<String>();
            for(var route:routes) {
                resolvePorts(route);
                String rid=id(route); owns("FIDS_PERMIT_ROUTE",rid,parent); retained.add(rid);
                upsert("FIDS_PERMIT_ROUTE",rid,fields("ID_PERMIT",parent,"ID_OPERATION",oid,"LEG_SEQUENCE",++sequence,
                    "ID_HOPO",text(doc.get("hopo")),"DEP_AIRPORT_CODE_IATA",upper(route.get("depAirportCodeIata")),
                    "DEP_AIRPORT_CODE_ICAO",upper(route.get("depAirportCodeIcao")),"ARR_AIRPORT_CODE_IATA",upper(route.get("arrAirportCodeIata")),
                    "ARR_AIRPORT_CODE_ICAO",upper(route.get("arrAirportCodeIcao")),"DEP_TIME",time(route.get("depTime")),
                    "ARR_TIME",time(route.get("arrTime")),"DEP_NEXT_DAY",day(route.get("depNextDay")),"ARR_NEXT_DAY",day(route.get("arrNextDay")),
                    "CODE_SHARES",text(route.get("codeShares")),"DATA_SOURCE",source));
            }
            for(var old:jdbc.queryForList("select ID from FIDS_PERMIT_ROUTE where ID_OPERATION=?",oid))
                if(!retained.contains(text(old.get("ID")))) jdbc.update("delete from FIDS_PERMIT_ROUTE where ID=?",old.get("ID"));
            op.put("routes",routes);
        }
        var aircraft=rows(doc.get("aircraft")); var aircraftIds=new ArrayList<String>();
        for(var a:aircraft) {
            String external=text(a.get("externalId"));
            String operation=text(a.get("operationId"));
            if(!external.isEmpty() && text(a.get("id")).isEmpty()) {
                var old=one("select ID from FIDS_PERMIT_AIRCRAFT where ID_PERMIT=? and FPOS_AIRCRAFT_ID=?",parent,external);
                if(old!=null) a.put("id",old.get("ID"));
            }
            if(!operation.isEmpty()) owns("FIDS_PERMIT_OPERATION",operation,parent);
            String aid=id(a); owns("FIDS_PERMIT_AIRCRAFT",aid,parent); aircraftIds.add(aid);
            if(!text(a.get("referenceAircraftId")).isEmpty() && !text(a.get("referenceAircraftId")).equals(external))
                supersede("FIDS_PERMIT_AIRCRAFT","FPOS_AIRCRAFT_ID",text(a.get("referenceAircraftId")),referenceParents(doc,parent,references(doc)));
            upsert("FIDS_PERMIT_AIRCRAFT",aid,fields("ID_PERMIT",parent,"ID_OPERATION",operation,"FPOS_AIRCRAFT_ID",external,
                "REGN",registration(a.get("registration")),"AIRCRAFT_ICAO",upper(a.get("aircraftIcao")),"AIRCRAFT_IATA",upper(a.get("aircraftIata")),
                "AIRCRAFT_MODEL",text(a.get("model")),"MAX_SEAT",text(a.get("maxSeat")),"MTOW",text(a.get("mtow")),
                "OWNER_NAME",text(a.get("owner")),"REF_ACTION",text(a.get("refAction")),"REF_AIRCRAFT_ID",text(a.get("referenceAircraftId")),
                "ACTIVE_FLAG",active(a)?"Y":"N"));
        }
        var submittedOperations=operations.stream().map(o->text(o.get("id"))).collect(Collectors.toSet());
        for(var old:jdbc.queryForList("select ID,ID_OPERATION from FIDS_PERMIT_AIRCRAFT where ID_PERMIT=?",parent))
            if(!aircraftIds.contains(text(old.get("ID"))) && (!actor.equals("FPOS") || (category.equals("S")&&submittedOperations.contains(text(old.get("ID_OPERATION"))))))
                jdbc.update("update FIDS_PERMIT_AIRCRAFT set ACTIVE_FLAG='N' where ID=?",old.get("ID"));
        var locations=rows(doc.get("locations")); var locationIds=new ArrayList<String>();
        for(var location:locations) {
            String lid=text(location.get("id"));
            if(lid.isEmpty()) { lid=UUID.nameUUIDFromBytes((parent+":location:"+text(location.get("icao"))+":"+text(location.get("iata"))+":"+text(location.get("name"))+":"+text(location.get("latitude"))+":"+text(location.get("longitude"))).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(); location.put("id",lid); }
            owns("FIDS_PERMIT_PORT",lid,parent); locationIds.add(lid);
            if(text(location.get("name")).isEmpty()) throw new IllegalArgumentException("Location name is required");
            upsert("FIDS_PERMIT_PORT",lid,fields("ID_PERMIT",parent,"PORT_TYPE",text(location.get("portType")),
                "PORT_ICAO",upper(location.get("icao")),"PORT_IATA",upper(location.get("iata")),"PORT_NAME",text(location.get("name")),
                "LATITUDE",text(location.get("latitude")),"LONGITUDE",text(location.get("longitude")),"REF_ACTION",text(location.get("refAction")),"ACTIVE_FLAG",active(location)?"Y":"N"));
        }
        if(!actor.equals("FPOS"))for(var old:jdbc.queryForList("select ID from FIDS_PERMIT_PORT where ID_PERMIT=?",parent))
            if(!locationIds.contains(text(old.get("ID"))))jdbc.update("update FIDS_PERMIT_PORT set ACTIVE_FLAG='N' where ID=?",old.get("ID"));
        doc.put("operations",operations); doc.put("aircraft",aircraft); doc.put("locations",locations); doc.put("dataSource",source);
        return read(parent);
    }
    private void resolvePorts(Map<String,Object> route) {
        for(String side:List.of("dep","arr")) {
            String iata=upper(route.get(side+"AirportCodeIata")),icao=upper(route.get(side+"AirportCodeIcao"));
            var ports=jdbc.queryForList("select trim(APC3) IATA,trim(APC4) ICAO from FIDS_APTTAB where trim(APC3)=? or trim(APC4)=?",iata,icao);
            if(ports.size()==1) {
                if(iata.isEmpty()) route.put(side+"AirportCodeIata",ports.get(0).get("IATA"));
                if(icao.isEmpty()) route.put(side+"AirportCodeIcao",ports.get(0).get("ICAO"));
            }
            if(upper(route.get(side+"AirportCodeIata")).isEmpty() && upper(route.get(side+"AirportCodeIcao")).isEmpty())
                throw new IllegalArgumentException("Route airport is required");
        }
    }
    private static String time(Object value) {
        String result=text(value).replace(":","");
        if(!result.isEmpty()&&!result.matches("(?:[01][0-9]|2[0-3])[0-5][0-9]")) throw new IllegalArgumentException("Invalid route time");
        return result;
    }
    private static String calendar(Object value) {
        if(value==null)return "";
        if(value instanceof java.sql.Date d)return d.toLocalDate().toString();
        if(value instanceof Timestamp d)return d.toLocalDateTime().toLocalDate().toString();
        return value.toString().substring(0,10);
    }
    private static Map<String,Object> mapped(Map<String,Object> source,String... pairs) {
        var result=new LinkedHashMap<String,Object>();
        for(int i=0;i<pairs.length;i+=2) result.put(pairs[i],source.get(pairs[i+1]));
        return result;
    }
    @Transactional(readOnly=true)
    public Map<String,Object> read(String id) {
        var root=one("select * from FIDS_PERMIT where ID=?",id);
        if(root==null) throw new IllegalArgumentException("Permit not found");
        var doc=mapped(root,"id","ID","season","SEASON","permitNumber","PERMIT_NUMBER","operationCategory","OPERATION_CATEGORY","dataSource","DATA_SOURCE",
            "hopo","ID_HOPO","permitStatus","PERMIT_STATUS",
            "requestType","REQUEST_TYPE","dateTimeGroupName","DATE_TIME_GROUP_NAME","purposeOfFlight","PURPOSE_OF_FLIGHT",
            "permitRemark","PERMIT_REMARK","obligationRemark","OBLIGATION_REMARK","userRemark","USER_REMARK");
        doc.put("requestDate",calendar(root.get("REQUEST_DATE")));doc.put("approvalDate",calendar(root.get("APPROVE_DATE")));
        var operations=new ArrayList<Map<String,Object>>();
        for(var row:jdbc.queryForList("select * from FIDS_PERMIT_OPERATION where ID_PERMIT=? order by ID",id)) {
            if("B".equals(doc.get("operationCategory"))) {
                doc.put("validFrom",utcValue(row.get("VALID_FROM")));
                doc.put("validTo",utcValue(row.get("VALID_TO")));
                doc.put("referencePermitNumber",text(row.get("REF_PERMIT_NUMBER")));
                continue;
            }
            var op=mapped(row,"id","ID","externalId","FPOS_FLIGHT_ID","flightNumber","FLIGHT_NUMBER","carrierIata","CARRIER_IATA",
                "carrierIcao","CARRIER_ICAO","daysOfOperation","DAY_OF_OPERATION",
                "referencePermitNumber","REF_PERMIT_NUMBER","refAction","REF_ACTION","referenceFlightId","REF_FLIGHT_ID");
            op.put("validFrom",utcValue(row.get("VALID_FROM")));op.put("validTo",utcValue(row.get("VALID_TO")));
            op.put("active","Y".equals(row.get("ACTIVE_FLAG")));
            op.put("routes",jdbc.queryForList("select * from FIDS_PERMIT_ROUTE where ID_OPERATION=? order by LEG_SEQUENCE,ID",row.get("ID")).stream()
                .map(r->mapped(r,"id","ID","depAirportCodeIata","DEP_AIRPORT_CODE_IATA","depAirportCodeIcao","DEP_AIRPORT_CODE_ICAO",
                    "arrAirportCodeIata","ARR_AIRPORT_CODE_IATA","arrAirportCodeIcao","ARR_AIRPORT_CODE_ICAO","depTime","DEP_TIME",
                    "arrTime","ARR_TIME","depNextDay","DEP_NEXT_DAY","arrNextDay","ARR_NEXT_DAY","codeShares","CODE_SHARES")).toList());
            operations.add(op);
        }
        doc.put("operations",operations);
        doc.put("aircraft",jdbc.queryForList("select * from FIDS_PERMIT_AIRCRAFT where ID_PERMIT=? and ACTIVE_FLAG='Y' order by ID",id).stream()
            .map(r->mapped(r,"id","ID","operationId","ID_OPERATION","externalId","FPOS_AIRCRAFT_ID","registration","REGN",
                "aircraftIcao","AIRCRAFT_ICAO","aircraftIata","AIRCRAFT_IATA","model","AIRCRAFT_MODEL","maxSeat","MAX_SEAT",
                "mtow","MTOW","owner","OWNER_NAME","refAction","REF_ACTION","referenceAircraftId","REF_AIRCRAFT_ID")).toList());
        doc.put("locations",jdbc.queryForList("select * from FIDS_PERMIT_PORT where ID_PERMIT=? and ACTIVE_FLAG='Y' order by ID",id).stream()
            .map(r->mapped(r,"id","ID","name","PORT_NAME","portType","PORT_TYPE","icao","PORT_ICAO","iata","PORT_IATA",
                "latitude","LATITUDE","longitude","LONGITUDE","refAction","REF_ACTION")).toList());
        return doc;
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> documents() {
        return jdbc.queryForList("select ID from FIDS_PERMIT order by PERMIT_NUMBER,ID").stream()
            .map(row->read(text(row.get("ID")))).toList();
    }

    @Transactional(readOnly=true)
    public List<Map<String,Object>> search(Map<String,Object> doc,Map<String,Object> op,String hopo) {
        if(upper(doc.get("operationCategory")).equals("B"))return List.of();
        if(!active(op))return List.of();
        if(!text(doc.get("id")).isEmpty()&&upper(doc.get("operationCategory")).equals("N")&&rows(doc.get("aircraft")).stream().noneMatch(NormalizedPermitStore::active))return List.of();
        var probe=new LinkedHashMap<>(doc);probe.put("operations",List.of(op)); if(text(probe.get("permitNumber")).isEmpty())probe.put("permitNumber","PREVIEW"); validate(probe);
        var routes=rows(op.get("routes")); routes.forEach(this::resolvePorts);
        int offset=routes.stream().mapToInt(r->Math.max(day(r.get("depNextDay")),day(r.get("arrNextDay")))).max().orElse(0);
        LocalDateTime from=utcStart(op.get("validFrom"));
        LocalDateTime last=utcStart(op.get("validTo"));
        LocalDateTime to=last.plusDays(offset+1L);
        var arguments=new ArrayList<Object>(); arguments.add(hopo);arguments.add(from.format(AFT));arguments.add(to.format(AFT));arguments.add(from.format(AFT));arguments.add(to.format(AFT));
        String query="select URNO,FLNO,FLTN,ALC2,ALC3,ADID,HOPO,ORG3,DES3,SIBT,SOBT,REGN,ACT5 from FIDS_AFTTAB "+
            "where HOPO=? and (FTYP is null or FTYP not in ('X','N')) and ((ADID='A' and SIBT>=? and SIBT<?) or (ADID='D' and SOBT>=? and SOBT<?))";
        if(upper(doc.get("operationCategory")).equals("S")) {
            String number=upper(op.get("flightNumber")).replaceAll("\\s+","");
            String iata=upper(op.get("carrierIata")),icao=upper(op.get("carrierIcao"));
            if(number.matches("[0-9]+[A-Z]?"))number=(!icao.isEmpty()?icao:iata)+number;
            query+=" and (upper(replace(ALC2||FLTN,' ',''))=? or upper(replace(ALC3||FLTN,' ',''))=? or upper(replace(FLNO,' ',''))=?)";
            arguments.add(number);arguments.add(number);arguments.add(number);
        }
        var aircraft=rows(doc.get("aircraft")).stream().filter(NormalizedPermitStore::active)
            .filter(a->text(a.get("operationId")).isEmpty() || text(a.get("operationId")).equals(text(op.get("id")))).toList();
        if(upper(doc.get("operationCategory")).equals("N") && aircraft.isEmpty())throw new IllegalArgumentException("Non Scheduled requires aircraft");
        var result=new LinkedHashMap<String,Map<String,Object>>();
        for(var f:jdbc.queryForList(query+" order by URNO",arguments.toArray())) {
            boolean arrival="A".equals(upper(f.get("ADID")));
            String raw=text(f.get(arrival?"SIBT":"SOBT")); if(!raw.matches("[0-9]{14}"))continue;
            LocalDateTime scheduled;
            try { scheduled=LocalDateTime.parse(raw,AFT); } catch(DateTimeException e){continue;}
            Map<String,Object> matchedAircraft=null;
            for(var a:aircraft) {
                String registration=registration(a.get("registration")), actual=registration(f.get("REGN"));
                String type=upper(a.get("aircraftIcao"));
                if((registration.isEmpty() || registration.equals(actual)) && (type.isEmpty() || type.equals(upper(f.get("ACT5"))))) {matchedAircraft=a;break;}
            }
            if(!aircraft.isEmpty() && matchedAircraft==null)continue;
            for(var r:routes) {
                if(!hopo.equals(upper(r.get(arrival?"arrAirportCodeIata":"depAirportCodeIata"))) ||
                    !upper(f.get(arrival?"ORG3":"DES3")).equals(upper(r.get(arrival?"depAirportCodeIata":"arrAirportCodeIata"))))continue;
                String time=time(r.get(arrival?"arrTime":"depTime"));
                if(!time.isEmpty()&&!scheduled.format(DateTimeFormatter.ofPattern("HHmm")).equals(time))continue;
                var instant=scheduled.minusDays(day(r.get(arrival?"arrNextDay":"depNextDay")));
                if(instant.isBefore(from)||!instant.isBefore(last.plusDays(1)))continue;
                var operationDate=instant.minusSeconds(from.toLocalTime().toSecondOfDay()).toLocalDate();
                String dop=text(op.get("daysOfOperation"));if(dop.charAt(operationDate.getDayOfWeek().getValue()-1)=='-')continue;
                var row=mapped(f,"flightId","URNO","adid","ADID","registration","REGN","actType","ACT5","origin","ORG3","destination","DES3","sibt","SIBT","sobt","SOBT");
                row.put("flightId",text(f.get("URNO")));
                String carrier=!upper(f.get("ALC2")).isEmpty()?upper(f.get("ALC2")):upper(f.get("ALC3"));
                row.put("flightNumber",!carrier.isEmpty()?carrier+" "+text(f.get("FLTN")):text(f.get("FLNO")));
                row.put("aircraftId",matchedAircraft==null?null:matchedAircraft.get("id"));
                row.put("permitDate",scheduled.plusHours(7).toLocalDate().toString());
                result.put(text(f.get("URNO")),row);break;
            }
        }
        return List.copyOf(result.values());
    }

    @Transactional
    public void reconcile(Map<String,Object> doc,String actor) {
        reconcile(doc,actor,new HashSet<>(),false);
    }
    @Transactional
    public void reconcileSaved(Map<String,Object> doc,String actor) {
        reconcile(doc,actor,new HashSet<>(),true);
    }
    private void reconcile(Map<String,Object> doc,String actor,Set<String> visited,boolean saved) {
        if(!visited.add(text(doc.get("id"))))return;
        if("B".equals(upper(doc.get("operationCategory"))))return;
        jdbc.update("begin SYNC_PERMIT_OWNER(?,?); end;",doc.get("id"),saved?"SAVE":"REFRESH");
        for(String related:referenceParents(doc,text(doc.get("id")),references(doc)))
            if(!visited.contains(related))reconcile(read(related),actor,visited,false);
    }
    @Transactional
    public void cancel(String id) {
        var doc=read(id); String parent=text(doc.get("id"));
        jdbc.update("update FIDS_PERMIT set PERMIT_STATUS='C',UPDATED_DATE=?,UPDATED_USER='FPOS' where ID=? and PERMIT_STATUS='A'",Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC)),parent);
        jdbc.update("update FIDS_PERMIT_OPERATION set ACTIVE_FLAG='N',REF_ACTION='C' where ID_PERMIT=?",parent);
        jdbc.update("begin SYNC_PERMIT_OWNER(?,'CANCEL'); end;",parent);
    }

    @Transactional
    public void reconcileUrno(BigDecimal urno) {
        jdbc.update("begin SYNC_FLIGHT_PERMIT(?); end;",urno);
    }

    private static void normalizeFlightNumber(Map<String,Object> op) {
        if(upper(op.get("flightNumber")).matches("[0-9]{1,5}[A-Z]?")) return;
        var match=java.util.regex.Pattern.compile("^([A-Z0-9]{2}|[A-Z]{3})\\s*([0-9]{1,5}[A-Z]?)$").matcher(upper(op.get("flightNumber")));
        if(!match.matches())return;
        String carrier=match.group(1),field=carrier.length()==2?"carrierIata":"carrierIcao";
        if(!upper(op.get(field)).isEmpty()&&!carrier.equals(upper(op.get(field)))) {
            op.put("carrierIata","");op.put("carrierIcao","");
        }
        op.put(field,carrier);op.put("flightNumber",match.group(2));
    }

    public String resolvePermitSeason(Map<String,Object> doc,boolean fpos) {
        var periods="B".equals(upper(doc.get("operationCategory")))?List.of(doc):rows(doc.get("operations"));
        LocalDateTime from=null,to=null;
        for(var op:periods) {
            if(!active(op))continue;
            var first=utcStart(op.get("validFrom"));
            var last=utcStart(op.get("validTo"));
            if(first==null||last==null||last.isBefore(first))throw new IllegalArgumentException("Invalid operation dates");
            if(from==null||first.isBefore(from))from=first;
            if(to==null||last.isAfter(to))to=last;
        }
        return from==null?null:seasonForDates(from,to,fpos?text(doc.get("season")):"");
    }

    public String seasonForDates(LocalDateTime start,LocalDateTime end,String requested) {
        if(start==null||end==null||end.isBefore(start))throw new IllegalArgumentException("Invalid permit dates");
        LocalDate begin=start.plusHours(7).toLocalDate(),finish=end.plusHours(7).toLocalDate();
        var matches=new LinkedHashSet<String>();
        boolean suppliedMatches=requested.isBlank();
        for(var season:jdbc.queryForList("select SEAS,BEME,VPFR,VPTO from FIDS_SEATAB")) {
            String from=text(season.get("VPFR")),to=text(season.get("VPTO")),code=text(season.get("SEAS"));
            if(code.isEmpty()||from.length()<8||to.length()<8)continue;
            try {
                LocalDate first=from.length()==14?LocalDateTime.parse(from,AFT).plusHours(7).toLocalDate():LocalDate.parse(from.substring(0,8),DateTimeFormatter.BASIC_ISO_DATE);
                LocalDate last=to.length()==14?LocalDateTime.parse(to,AFT).plusHours(7).toLocalDate():LocalDate.parse(to.substring(0,8),DateTimeFormatter.BASIC_ISO_DATE);
                if(!begin.isBefore(first)&&!finish.isAfter(last)) {
                    matches.add(code);
                    suppliedMatches|=requested.equalsIgnoreCase(code)||requested.equalsIgnoreCase(text(season.get("BEME")));
                }
            } catch(java.time.format.DateTimeParseException ignored) { /* Skip invalid calendar records. */ }
        }
        if(matches.size()!=1)throw new IllegalArgumentException("All permit dates must fall within one defined Season.");
        if(!suppliedMatches)throw new IllegalArgumentException("FPOS Season does not match permit dates.");
        return matches.iterator().next();
    }

    private static void validateRoute(Map<String,Object> route,boolean fpos) {
        if(day(route.get("depNextDay"))<0||day(route.get("arrNextDay"))<0)throw new IllegalArgumentException("Next Day cannot be negative");
        time(route.get("depTime"));time(route.get("arrTime"));
        if(fpos&&(text(route.get("depTime")).isEmpty()||text(route.get("arrTime")).isEmpty()))
            throw new IllegalArgumentException("FPOS route times are required");
    }

    private List<String> referenceParents(Map<String,Object> doc,String parent,String references) {
        var result=new LinkedHashSet<String>();result.add(parent);
        if(!"FPOS".equals(doc.get("dataSource")))return List.copyOf(result);
        var numbers=Arrays.stream(text(references).split("\\|")).map(String::trim).filter(s->!s.isEmpty()).map(s->s.toUpperCase(Locale.ROOT)).distinct().toList();
        if(!numbers.isEmpty()) {
            var args=new ArrayList<Object>();args.add(doc.get("operationCategory"));args.addAll(numbers);
            String placeholders=numbers.stream().map(s->"?").collect(Collectors.joining(","));
            for(var row:jdbc.queryForList("select ID from FIDS_PERMIT where DATA_SOURCE='FPOS' and OPERATION_CATEGORY=? and upper(trim(PERMIT_NUMBER)) in ("+placeholders+")",args.toArray()))
                result.add(text(row.get("ID")));
        }
        return List.copyOf(result);
    }
    private String references(Map<String,Object> doc) {
        return text(doc.get("referencePermitNumber"))+"|"+rows(doc.get("operations")).stream().map(o->text(o.get("referencePermitNumber"))).collect(Collectors.joining("|"));
    }
    private void supersede(String table,String sourceColumn,String sourceId,List<String> parents) {
        var args=new ArrayList<Object>();args.add(sourceId);args.addAll(parents);
        jdbc.update("update "+table+" set ACTIVE_FLAG='N' where "+sourceColumn+"=? and ID_PERMIT in ("+parents.stream().map(s->"?").collect(Collectors.joining(","))+")",args.toArray());
    }
}

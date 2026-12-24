package sf.sfis.ifimsconnect.utility;

import java.nio.charset.StandardCharsets;
import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;

/** Maps the ICD business fields only. The original message is not stored in the database. */
public final class NormalizedFposPermitMapper {
    private NormalizedFposPermitMapper() {}
    private static String value(JsonNode node,String key) { return node.path(key).asText("").trim(); }
    private static Map<String,Object> fields(Object... values) {
        var map=new LinkedHashMap<String,Object>();
        for(int i=0;i<values.length;i+=2)map.put((String)values[i],values[i+1]);
        return map;
    }
    private static String uuid(String key) { return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString(); }
    private static Map<String,Object> aircraft(JsonNode a,String id,String operation) {
        return fields("id",id,"operationId",operation,"externalId",value(a,"acfID"),"registration",FposPermitMapper.registration(value(a,"regNo")),
            "aircraftIcao",value(a,"acftICAO"),"aircraftIata",value(a,"acftIATA"),"model",value(a,"acftModel"),
            "maxSeat",value(a,"maxSeat"),"mtow",value(a,"mtow"),"owner",value(a,"owner"),"refAction",value(a,"acfRefAction"),
            "referenceAircraftId",value(a,"refAcfID"));
    }
    public static Map<String,Object> document(FposPermitJson.Response response) {
        if(response.type()==FposPermitJson.Type.NO_DETAIL)return Map.of();
        JsonNode p=response.permit();
        String category=switch(response.type()){case SCHEDULE->"S";case NON_SCHEDULE->"N";case BLOCK->"B";default->throw new IllegalArgumentException();};
        var doc=fields("permitNumber",value(p,"pmtNo"),"operationCategory",category,"dataSource","FPOS",
            "season",value(p,"season"),"requestDate",value(p,"reqDate"),"approvalDate",value(p,"apvDate"),"requestType",value(p,"reqType"),
            "purposeOfFlight",value(p,"purposeOfFlt"),"validFrom",value(p,"operDateFr"),"validTo",value(p,"operDateTo"),
            "referencePermitNumber",value(p,"relatePmt"),"permitRemark",remarks(p,"noteLst","note"),
            "obligationRemark",remarks(p,"conditionLst","condition"));
        var operations=new ArrayList<Map<String,Object>>();
        var aircraft=new ArrayList<Map<String,Object>>();
        if(!category.equals("B"))for(JsonNode f:p.path("fltLst")) {
            String external=value(f,"fltID");
            if(external.isEmpty())throw new IllegalArgumentException("FPOS fltID is required");
            String oid=uuid(value(p,"pmtNo")+"\u001f"+category+"\u001f"+external);
            var op=fields("id",oid,"externalId",external,"flightNumber",value(f,"fltNo"),"carrierIata",value(f,"carrierIATA"),
                "carrierIcao",value(f,"carrierICAO"),"validFrom",value(f,"operDateFr"),"validTo",value(f,"operDateTo"),
                "daysOfOperation",FposPermitMapper.formatDop(value(f,"dop")),
                "referencePermitNumber",value(f,"relatePmt"),"refAction",value(f,"refAction").isEmpty()?"A":value(f,"refAction"),
                "referenceFlightId",value(f,"refFltID"));
            var routes=new ArrayList<Map<String,Object>>();
            for(JsonNode r:f.path("rteBreak"))routes.add(fields("depAirportCodeIata",value(r,"depIATA"),"depAirportCodeIcao",value(r,"depICAO"),
                "arrAirportCodeIata",value(r,"arrIATA"),"arrAirportCodeIcao",value(r,"arrICAO"),"depTime",value(r,"etdUTC"),
                "arrTime",value(r,"etaUTC"),"depNextDay",offset(r,"etdNextday"),"arrNextDay",offset(r,"etaNextday"),
                "codeShares",value(r,"codeshare")));
            op.put("routes",routes);operations.add(op);
            if(category.equals("S")) {
                String[] reg=value(f,"regNo").split("\\|",-1),type=value(f,"acftICAO").split("\\|",-1),
                    iata=value(f,"acftIATA").split("\\|",-1),seat=value(f,"maxSeat").split("\\|",-1),mtow=value(f,"mtow").split("\\|",-1);
                int count=Math.max(reg.length,type.length);
                for(String[] list:List.of(reg,type,iata,seat,mtow))if(list.length!=1&&list.length!=count)
                    throw new IllegalArgumentException("Aircraft list positions do not match; cannot infer registration/type pairing");
                for(int i=0;i<count;i++)aircraft.add(fields("id",uuid(oid+":aircraft:"+i),"operationId",oid,
                    "registration",FposPermitMapper.registration(at(reg,i)),"aircraftIcao",at(type,i),"aircraftIata",at(iata,i),"maxSeat",at(seat,i),"mtow",at(mtow,i)));
            }
        }
        if(!category.equals("S"))for(JsonNode a:p.path(category.equals("B")?"blockAcftLst":"acftLst"))aircraft.add(aircraft(a,"",""));
        var locations=new ArrayList<Map<String,Object>>();
        for(JsonNode l:p.path("portLst"))locations.add(fields("portType",value(l,"portType"),"icao",value(l,"portICAO"),"iata",value(l,"portIATA"),
            "name",value(l,"portName"),"latitude",value(l,"lat"),"longitude",value(l,"lon"),"refAction",value(l,"portRefAction")));
        doc.put("operations",operations);doc.put("aircraft",aircraft);doc.put("locations",locations);
        return doc;
    }
    private static String at(String[] values,int index){return values[values.length==1?0:index];}
    private static int offset(JsonNode node,String key){String value=value(node,key);if(value.isEmpty())return 0;if(!value.matches("[0-9]+"))throw new IllegalArgumentException("Invalid "+key);return Integer.parseInt(value);}
    private static String remarks(JsonNode p,String list,String field) {
        var result=new ArrayList<String>();for(JsonNode node:p.path(list))if(!value(node,field).isEmpty())result.add(value(node,field));
        return String.join("\n",result);
    }
}

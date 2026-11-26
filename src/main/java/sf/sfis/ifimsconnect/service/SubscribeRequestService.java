package sf.sfis.ifimsconnect.service;

import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sf.sfis.ifimsconnect.MQArtemisProducer;
import sf.sfis.ifimsconnect.aodb.Body;
import sf.sfis.ifimsconnect.aodb.Control;
import sf.sfis.ifimsconnect.aodb.Envelope;
import sf.sfis.ifimsconnect.aodb.Header;
import sf.sfis.ifimsconnect.aodb.Request;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscribeRequestService {
	private final MQArtemisProducer artemisProducer;

	// Cached JAXBContext — thread-safe, built once instead of per request.
	private static final JAXBContext ENVELOPE_CTX = newContext();

	private static JAXBContext newContext() {
		try {
			return JAXBContext.newInstance(Envelope.class);
		} catch (JAXBException e) {
			throw new IllegalStateException("Failed to init JAXBContext for Envelope", e);
		}
	}

	public void subscribe(String hopo, String starttime, String endtime, String dataType) {
		try {
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
	        LocalDateTime today = LocalDateTime.now();
	        String currentDate = today.format(formatter);
	        		
			Header header = new Header();
			Control control = new Control();
			control.setMessageVersion("1.4");
			control.setMessageType("SUBSCRIBE");
			control.setConfirmType("NACK");
			control.setSender("IFIMS");
			control.setTimestamp(currentDate);
			Request request = new Request();
			request.setDatatype(dataType);//"pl_turn"
			request.setKeepSubscription("Y");
			request.setStartTime(starttime);
			request.setEndTime(endtime);
			control.setRequest(request);
			header.setControl(control);
			Body body = new Body();

			Envelope envelope = new Envelope();
			envelope.setHeader(header);
			envelope.setBody(body);

			// Marshal to XML String
			StringWriter writer = new StringWriter();
			JAXBContext context = ENVELOPE_CTX;
			Marshaller marshaller = context.createMarshaller();
			marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
			marshaller.marshal(envelope, writer);

			log.info(hopo+" : Subscribe "+dataType+" from "+starttime+" to "+endtime);

			/* artemisProducer.sendMessage("AOS_SUBSCRIBE_PLTURN_IN_"+hopo, hopo, writer.toString()); */
			artemisProducer.sendMessage("AQ_FROM_FIDS_AOT_AOS_TST", hopo, writer.toString());
		} catch (JAXBException e) {
        	log.error("subscribe: ", e);
			throw new IllegalStateException("Could not build SUBSCRIBE XML", e);
		}
	}
	
	public void requestDataset(String hopo, String starttime, String endtime, String dataType) {
		//log.info("Request Dataset...");
		try {
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
	        LocalDateTime today = LocalDateTime.now();
	        String currentDate = today.format(formatter);
	        
			Header header = new Header();
			Control control = new Control();
			control.setMessageVersion("1.4");
			control.setMessageType("DATASET");
			control.setConfirmType("NACK");
			control.setSender("IFIMS");
			control.setTimestamp(currentDate);
			Request request = new Request();
			request.setDatatype(dataType);//"pl_turn","pl_desk"
			request.setStartTime(starttime);
			request.setEndTime(endtime);
			control.setRequest(request);
			header.setControl(control);
			Body body = new Body();

			Envelope envelope = new Envelope();
			envelope.setHeader(header);
			envelope.setBody(body);

			// Marshal to XML String
			StringWriter writer = new StringWriter();
			JAXBContext context = ENVELOPE_CTX;
			Marshaller marshaller = context.createMarshaller();
			marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
			marshaller.marshal(envelope, writer);

			log.info(hopo+" : Request "+dataType+" from "+starttime+" to "+endtime);
			//log.info(writer.toString());
			/* artemisProducer.sendMessage("AOS_SUBSCRIBE_PLTURN_IN_"+hopo, hopo, writer.toString()); */
			artemisProducer.sendMessage("AQ_FROM_FIDS_AOT_AOS_TST", hopo, writer.toString());
		} catch (JAXBException e) {
        	log.error("requestDataset: ", e);
			throw new IllegalStateException("Could not build DATASET XML", e);
//			e.printStackTrace();
		}
	}

	//For test only
//	public static void main(String[] args) {
//		try {
//			Header header = new Header();
//			Control control = new Control();
//			control.setMessageId("localhost:2d970033:195f1193a55:-12d5");
//			control.setMessageVersion("1.4");
//			control.setMessageType("SUBSCRIBE");
//			control.setSender("FIDS");
//			control.setTimestamp("2025-04-01T21:32:00");
//			Request request = new Request();
//			request.setDatatype("pl_turn");
//			request.setStartTime("2025-05-09T00:00:00");
//			request.setEndTime("2025-05-09T23:59:59");
//			control.setRequest(request);
//			header.setControl(control);
//			Body body = new Body();
//
//			Envelope envelope = new Envelope();
//			envelope.setHeader(header);
//			envelope.setBody(body);
//
//			// Marshal to XML String
//			StringWriter writer = new StringWriter();
//			JAXBContext context = JAXBContext.newInstance(Envelope.class);
//			Marshaller marshaller = context.createMarshaller();
//			marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
//			marshaller.marshal(envelope, writer);
//			String xmlPayload = writer.toString();
////			artemisProducer.sendMessage("AQ_FROM_FIDS_AOT_AOS_TST", xmlPayload);
//
//		} catch (JAXBException e) {
//			e.printStackTrace();
//		}
//	}
}

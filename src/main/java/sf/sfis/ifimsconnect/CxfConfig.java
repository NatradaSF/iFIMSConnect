package sf.sfis.ifimsconnect;

import org.apache.cxf.Bus;
import org.apache.cxf.jaxws.EndpointImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.xml.ws.Endpoint;
import sf.sfis.ifimsconnect.service.ESBRequestService;

@Configuration
public class CxfConfig {
    @Bean
    public Endpoint endpointRequestInbound(ESBRequestService service, Bus bus) {
        EndpointImpl endpoint = new EndpointImpl(bus, service);
        endpoint.publish("/request"); // WSDL at /services/request?wsdl
        return endpoint;
    }
}

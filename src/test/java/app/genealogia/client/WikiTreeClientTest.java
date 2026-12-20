package app.genealogia.client;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import app.genealogia.client.FuenteGenealogica.CriteriosBusqueda;
import app.genealogia.config.WikiTreeProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class WikiTreeClientTest {

    @Test
    void losValoresDelUsuarioNoPuedenAnadirParametros() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        WikiTreeClient cliente = new WikiTreeClient(builder, new ObjectMapper(),
                new WikiTreeProperties("https://wikitree.test/api.php", "app"));

        String[] uriVista = new String[1];
        servidor.expect(requestTo(new org.hamcrest.BaseMatcher<String>() {
                    @Override
                    public boolean matches(Object actual) {
                        uriVista[0] = String.valueOf(actual);
                        return true;
                    }

                    @Override
                    public void describeTo(org.hamcrest.Description description) {
                        description.appendText("cualquier URI");
                    }
                }))
                .andRespond(withSuccess("[{\"status\":0,\"matches\":[],\"total\":0}]", MediaType.APPLICATION_JSON));

        cliente.buscar(new CriteriosBusqueda("Ana&action=getProfile#x", null, null, null, 5, 0));

        assertTrue(uriVista[0].contains("FirstName=Ana%26action%3DgetProfile%23x"), uriVista[0]);
        assertTrue(uriVista[0].split("action=").length == 2, "solo una accion: " + uriVista[0]);
    }
}

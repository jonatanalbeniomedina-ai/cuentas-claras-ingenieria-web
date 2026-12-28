package co.cun.gastos;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Pruebas de la API de Cuentas Claras: sesión, aislamiento entre usuarios, validaciones,
 * resumen mensual, alertas de presupuesto y metas de ahorro.
 *
 * @author jmedina
 */
@SpringBootTest
@AutoConfigureMockMvc
class GastosApiTest {

    private static final String PASSWORD = "Clave12345";

    @Autowired
    MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    // ---------- ayudas ----------

    /** Registra un usuario nuevo con correo único y devuelve su token. */
    private String register() throws Exception {
        String body = "{\"name\":\"Ana\",\"email\":\"" + UUID.randomUUID() + "@mail.test\",\"password\":\"" + PASSWORD + "\"}";
        MvcResult r = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return tree(r).get("token").asText();
    }

    private JsonNode tree(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private MvcResult send(String method, String url, String token, String body) throws Exception {
        var req = method.equals("POST") ? post(url) : method.equals("DELETE") ? delete(url) : get(url);
        req.header("Authorization", "Bearer " + token);
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(req).andReturn();
    }

    /** Busca el id de una categoría por nombre entre las del usuario. */
    private long categoryId(String token, String name) throws Exception {
        for (JsonNode c : tree(send("GET", "/api/categories", token, null))) {
            if (c.get("name").asText().equals(name)) {
                return c.get("id").asLong();
            }
        }
        throw new AssertionError("No existe la categoría " + name);
    }

    private MvcResult addTx(String token, long category, String amount, String date) throws Exception {
        return send("POST", "/api/transactions", token,
                "{\"categoryId\":" + category + ",\"amount\":" + amount + ",\"occurredOn\":\"" + date + "\"}");
    }

    // ---------- sesión ----------

    @Test
    void registroCreaCuentaConCategoriasIniciales() throws Exception {
        String t = register();
        mvc.perform(get("/api/categories").header("Authorization", "Bearer " + t))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(8)));
    }

    @Test
    void registroConClaveCortaDevuelve400IndicandoElCampo() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"email\":\"a@mail.test\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.password").exists());
    }

    @Test
    void registroConCorreoRepetidoDevuelve409() throws Exception {
        String body = "{\"name\":\"Luis\",\"email\":\"repetido@mail.test\",\"password\":\"" + PASSWORD + "\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void loginCorrectoDevuelveTokenYIncorrectoDevuelve401() throws Exception {
        String body = "{\"name\":\"Eva\",\"email\":\"eva@mail.test\",\"password\":\"" + PASSWORD + "\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"eva@mail.test\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"eva@mail.test\",\"password\":\"incorrecta1\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenOConTokenFalsoLaApiDevuelve401() throws Exception {
        mvc.perform(get("/api/transactions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/transactions").header("Authorization", "Bearer token.falso.xyz"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- movimientos ----------

    @Test
    void movimientoConMontoCeroOSinFechaDevuelve400() throws Exception {
        String t = register();
        long cat = categoryId(t, "Alimentación");
        assertEquals(400, addTx(t, cat, "0", "2026-12-05").getResponse().getStatus());
        assertEquals(400, addTx(t, cat, "-5", "2026-12-05").getResponse().getStatus());
        assertEquals(400, send("POST", "/api/transactions", t,
                "{\"categoryId\":" + cat + ",\"amount\":10}").getResponse().getStatus());
    }

    @Test
    void unUsuarioNoPuedeUsarLaCategoriaDeOtro() throws Exception {
        String ana = register();
        String luis = register();
        long catDeAna = categoryId(ana, "Transporte");
        assertEquals(404, addTx(luis, catDeAna, "10", "2026-12-05").getResponse().getStatus());
    }

    @Test
    void cadaUsuarioSoloVeSusMovimientos() throws Exception {
        String ana = register();
        String luis = register();
        assertEquals(201, addTx(ana, categoryId(ana, "Alimentación"), "25.50", "2026-12-05").getResponse().getStatus());
        mvc.perform(get("/api/transactions").header("Authorization", "Bearer " + luis))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/transactions").header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void elFiltroPorMesSoloDevuelveEseMes() throws Exception {
        String t = register();
        long cat = categoryId(t, "Ocio");
        addTx(t, cat, "10", "2026-11-30");
        addTx(t, cat, "20", "2026-12-01");
        addTx(t, cat, "30", "2026-12-31");
        mvc.perform(get("/api/transactions").param("month", "2026-12").header("Authorization", "Bearer " + t))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void noSePuedeBorrarUnaCategoriaConMovimientos() throws Exception {
        String t = register();
        long cat = categoryId(t, "Salud");
        addTx(t, cat, "15", "2026-12-02");
        assertEquals(409, send("DELETE", "/api/categories/" + cat, t, null).getResponse().getStatus());
    }

    // ---------- resumen, presupuestos y metas ----------

    @Test
    void elResumenCalculaIngresosGastosYBalance() throws Exception {
        String t = register();
        addTx(t, categoryId(t, "Salario"), "1000", "2026-12-01");
        addTx(t, categoryId(t, "Alimentación"), "300", "2026-12-03");
        addTx(t, categoryId(t, "Transporte"), "200", "2026-12-04");
        addTx(t, categoryId(t, "Transporte"), "999", "2026-11-04");
        mvc.perform(get("/api/summary").param("month", "2026-12").header("Authorization", "Bearer " + t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.income").value(1000))
                .andExpect(jsonPath("$.expenses").value(500))
                .andExpect(jsonPath("$.balance").value(500))
                .andExpect(jsonPath("$.expensesByCategory", hasSize(2)));
    }

    @Test
    void elPresupuestoPasaDeOkAWarningYExceeded() throws Exception {
        String t = register();
        long cat = categoryId(t, "Ocio");
        assertEquals(201, send("POST", "/api/budgets", t,
                "{\"categoryId\":" + cat + ",\"month\":\"2026-12\",\"limitAmount\":100}").getResponse().getStatus());
        addTx(t, cat, "50", "2026-12-05");
        assertEquals("OK", nivel(t));
        addTx(t, cat, "35", "2026-12-06");
        assertEquals("WARNING", nivel(t));
        addTx(t, cat, "30", "2026-12-07");
        assertEquals("EXCEEDED", nivel(t));
    }

    private String nivel(String token) throws Exception {
        return tree(send("GET", "/api/budgets?month=2026-12", token, null)).get(0).get("level").asText();
    }

    @Test
    void noSePuedePresupuestarUnaCategoriaDeIngreso() throws Exception {
        String t = register();
        long salario = categoryId(t, "Salario");
        assertEquals(400, send("POST", "/api/budgets", t,
                "{\"categoryId\":" + salario + ",\"month\":\"2026-12\",\"limitAmount\":100}").getResponse().getStatus());
    }

    @Test
    void laMetaSeCompletaConLosAportes() throws Exception {
        String t = register();
        JsonNode meta = tree(send("POST", "/api/goals", t, "{\"name\":\"Viaje\",\"targetAmount\":200}"));
        long id = meta.get("id").asLong();
        JsonNode medio = tree(send("POST", "/api/goals/" + id + "/contributions", t, "{\"amount\":100}"));
        assertEquals(50.0, medio.get("progressPercent").asDouble());
        assertEquals(false, medio.get("completed").asBoolean());
        JsonNode lleno = tree(send("POST", "/api/goals/" + id + "/contributions", t, "{\"amount\":100}"));
        assertEquals(true, lleno.get("completed").asBoolean());
    }
}

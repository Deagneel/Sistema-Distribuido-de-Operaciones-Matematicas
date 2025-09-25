import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.util.*;
import java.lang.Math;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

public class WebServer {
    private static final String TASK_ENDPOINT = "/isprime";
    private static final String SEARCH_ENDPOINT = "/operacion";

    private final int port;
    private HttpServer server;

    public static void main(String[] args) {
        int serverPort = 8080;
        if (args.length == 1) {
            serverPort = Integer.parseInt(args[0]);
        }

        WebServer webServer = new WebServer(serverPort);
        webServer.startServer();

        System.out.println("Servidor escuchando en el puerto " + serverPort);
    }

    public WebServer(int port) {
        this.port = port;
    }

    public void startServer() {
        try {
            this.server = HttpServer.create(new InetSocketAddress(port), 0);
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }

        HttpContext taskContext = server.createContext(TASK_ENDPOINT);
        HttpContext searchContext = server.createContext(SEARCH_ENDPOINT);

        taskContext.setHandler(this::handleTaskRequest);
        searchContext.setHandler(this::handleStatusSearchRequest);

        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
    }

    private void handleTaskRequest(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equalsIgnoreCase("get")) {
            exchange.close();
            return;
        }

        Headers headers = exchange.getRequestHeaders();
        if (headers.containsKey("X-Test") && headers.get("X-Test").get(0).equalsIgnoreCase("true")) {
            String dummyResponse = "123\n";
            sendResponse(dummyResponse.getBytes(), exchange);
            return;
        }

        boolean isDebugMode = false;
        if (headers.containsKey("X-Debug") && headers.get("X-Debug").get(0).equalsIgnoreCase("true")) {
            isDebugMode = true;
        }

        long startTime = System.nanoTime();
        /* Aquí obtenemos los bytes de la query del URL para mandarlos */
        String queryBytes = exchange.getRequestURI().getQuery();        
        byte[] requestBytes = queryBytes.getBytes();
        byte[] responseBytes = calculateResponse(requestBytes);

        long finishTime = System.nanoTime();

        if (isDebugMode) {
            String debugMessage = String.format("La operación tomó %d nanosegundos", finishTime - startTime);
            exchange.getResponseHeaders().put("X-Debug-Info", Arrays.asList(debugMessage));
        }

        sendResponse(responseBytes, exchange);
    }

    private byte[] calculateResponse(byte[] requestBytes) {
        WebClient cliente = new WebClient();
        String query = new String(requestBytes);
        System.out.println("Se esta recibiendo desde el navegador lo siguiente: " + query);
        System.out.println("Enviando los parametros al servidor http://localhost:8082/operacion");
        String result = cliente.sendTask("http://localhost:8082/operacion", requestBytes).join();
        System.out.println("Recibiendo la respuesta del servidor http://localhost:8082/operacion");
        System.out.println(result);
        return result.getBytes();
    }

    private Map<String, BigInteger> queryToMap(String query) {
        if(query == null) {
            return null;
        }
        Map<String, BigInteger> result = new HashMap<>();
        for (String param : query.split("&")) {
            String[] entry = param.split("=");
            if (entry.length > 1) {
                result.put(entry[0], new BigInteger(entry[1]));
            }else{
                result.put(entry[0], new BigInteger(""));
            }
        }
        return result;
    }

    private void handleStatusSearchRequest(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equalsIgnoreCase("post")) {
            exchange.close();
            return;
        }

        byte[] requestBytes = exchange.getRequestBody().readAllBytes();
        byte[] responseBytes = multiplicarNums(requestBytes);


        sendResponse(responseBytes, exchange);
    }

    private byte[] multiplicarNums(byte[] requestBytes) {
        String bodyString = new String(requestBytes);
        int auxiliar = 0;
        String result;
        System.out.println("Se recibieron los parametros: " + bodyString);
        Map <String, BigInteger> numeros = queryToMap(bodyString);
        System.out.println("Calculando si es primo: " + numeros.get("numero"));
        int w = numeros.get("numero").intValue();

        for (int x = 0; x < w; x++){
        	BigInteger i = BigInteger.valueOf(x);
        	BigInteger r = numeros.get("numero").mod(i);
        	
        }

        if (auxiliar == 2){
        	result = "Es un numero primo";
        }else{
        	result = "No es un numero primo";
        }
        
        return String.format("%s\n", result).getBytes();
    }

    private void sendResponse(byte[] responseBytes, HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(200, responseBytes.length);
        OutputStream outputStream = exchange.getResponseBody();
        outputStream.write(responseBytes);
        outputStream.flush();
        outputStream.close();
        exchange.close();
    }
}

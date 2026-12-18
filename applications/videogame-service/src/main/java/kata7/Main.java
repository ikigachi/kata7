package kata7;

public class Main {

    public static void main(String[] args) throws Exception {
        if (args.length < 3 || args.length > 4) {
            throw new IllegalArgumentException("Usage: java -jar videogame-service-1.0.jar <node-id> <host> <port> [consul-url]");
        }
        String consul = args.length == 4 ? args[3] : null;
        new Webservice(args[0], args[1], Integer.parseInt(args[2]), consul).start();
    }
}

package kata7;

public class Main {

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            throw new IllegalArgumentException("Usage: java -jar videogame-service-1.0.jar <node-id> <host> <port>");
        }
        new Webservice(args[0], args[1], Integer.parseInt(args[2])).start();
    }
}

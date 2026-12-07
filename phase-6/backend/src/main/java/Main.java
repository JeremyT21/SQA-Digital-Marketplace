// CLI entry point that runs BackEnd and exits with its status code.
public class Main {
    // Starts the back end with command-line arguments and exits.
    public static void main(String[] args) {
        BackEnd backEnd = new BackEnd();
        System.exit(backEnd.executeBackEnd(args));
    }
}

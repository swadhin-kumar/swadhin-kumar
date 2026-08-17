public class RemoteService {
    public String riskyCall() {
        // Simulate a flaky remote call (70% chance of failure)
        if (Math.random() < 0.7) {
            throw new RuntimeException("Service unavailable");
        }
        return "Success response";
    }
}

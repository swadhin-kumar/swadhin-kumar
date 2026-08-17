public class Demo {
    public static void main(String[] args) throws InterruptedException {
        RemoteService service = new RemoteService();
        CircuitBreaker breaker = new CircuitBreaker(3, 5000); // trip after 3 failures, retry after 5s

        for (int i = 0; i < 15; i++) {
            String result = breaker.call(
                service::riskyCall,
                () -> "Fallback response"
            );
            System.out.printf("Call %d -> %s (state=%s)%n", i, result, breaker.getState());
            Thread.sleep(1000);
        }
    }
}

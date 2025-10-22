import bootstrap.Bootstrap;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.service.ScrollService;

/**
 * Main application class
 *
 * Entry point for the Currency Converter application
 */

public class App {
    public static void main(String[] args) {
        // Start the authentication UI
        ui.AuthUI authUI = new ui.AuthUI();
        authUI.start();
        
        /* 
        // build service (initialises JSON DB and repo)
        ScrollService svc = Bootstrap.scrollService();

        // upload then download
        ScrollId id = svc.upload("Hello", "U1", "text/plain", "hi".getBytes());
        Scroll s = svc.download(id);

        System.out.println(s.title() + " " + s.sizeBytes()); // expect: Hello 2

        ScrollId id2 = svc.upload("great!", "U2", "application/pdf", "cool".getBytes());
        svc.download(id2);
        svc.download(id2);

        svc.list();
        */
    }
    public int add(int a, int b) { return a + b; }
    public boolean isEven(int x) { return x % 2 == 0; }
    public String greet(String name) { return "Hello, " + name; }

    
}

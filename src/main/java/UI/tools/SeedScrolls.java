package ui.tools;

// ...existing code...
import bootstrap.Bootstrap;
import scroll.model.ScrollId;
import scroll.service.ScrollService;

public class SeedScrolls {
    public static void main(String[] args) {
        ScrollService svc = Bootstrap.scrollService();

        // create a few sample scrolls
        ScrollId a = svc.upload("Hello World", "U1", "text/plain", "hi".getBytes());
        System.out.println("Created: " + a);

        ScrollId b = svc.upload("Great PDF", "U2", "application/pdf", "pdf-bytes".getBytes());
        System.out.println("Created: " + b);

        ScrollId c = svc.upload("Notes", "U3", "text/plain", "some notes".getBytes());
        System.out.println("Created: " + c);
    }
}
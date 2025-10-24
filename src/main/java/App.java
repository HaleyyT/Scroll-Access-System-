import bootstrap.Bootstrap;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.service.FileRow;
import scroll.service.Page;
import scroll.service.PageRequest;
import scroll.service.ScrollService;
<<<<<<< HEAD
import ui.GuestViewScroll;
=======
import scroll.service.TableController;
import ui.GuestViewScroll;
import ui.TableView;
>>>>>>> origin/search-filter

/**
 * Main application class
 *
 * Entry point for the Currency Converter application
 */

public class App {
    public static void main(String[] args) {
        // Start the authentication UI
        //ui.AuthUI authUI = new ui.AuthUI();
        //authUI.start();
        
        // build service (initialises JSON DB and repo)
        ScrollService svc = Bootstrap.scrollService();


        // upload then download
        ScrollId id = svc.upload("Hello", "U1", "text/plain", "hi".getBytes());
        Scroll s = svc.download(id);

        System.out.println(s.title() + " " + s.sizeBytes()); // expect: Hello 2

        ScrollId id2 = svc.upload("great!", "U2", "application/pdf", "cool".getBytes());
        svc.download(id2);
        svc.download(id2);

        ScrollId id3 = svc.upload("yolo", "U3", "text/plain", "yukichi".getBytes());

        svc.list();

        // display guest view scroll
        GuestViewScroll.showTable();

<<<<<<< HEAD
        */

        }
=======
        // Search and filter scroll 
        GuestViewScroll.searchAndFilter();
>>>>>>> origin/search-filter

        // TABLE CONTROLLER
        String search     = "u3";
        String owner      = null;
        String typePrefix = "text/plain";
        int page          = 0;
        int size          = 5;

        Page<FileRow> result = svc.list(
            search, owner, typePrefix,
            ScrollService.sortByTitle(),
            new PageRequest(page, size)
        );

        TableController tc = new TableController(result.content());
        tc.setPageSize(size);
        TableView.renderPage(tc);

        System.out.printf("Showing page %d/%d, total=%d%n",
            result.page()+1, Math.max(1, result.totalPages()), result.totalElements());

    
    }
<<<<<<< HEAD
=======
 
}



/*
import bootstrap.Bootstrap;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.service.FileRow;
import scroll.service.Page;
import scroll.service.PageRequest;
import scroll.service.ScrollService;
import scroll.service.TableController;
import ui.TableView;
 */
>>>>>>> origin/search-filter

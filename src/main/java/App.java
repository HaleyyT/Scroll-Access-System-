import bootstrap.Bootstrap;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.service.FileRow;
import scroll.service.Page;
import scroll.service.PageRequest;
import scroll.service.ScrollService;
import scroll.service.TableController;
import ui.GuestViewScroll;
import ui.TableView;
import auth.model.AuthResult;
import auth.repository.UserRepository;
import auth.service.AuthService;
import auth.service.AuthServiceImpl;
import internal.models.Database;

/**
 * Main application class
 *
 * Entry point for the Currency Converter application
 */

public class App {
    public static void main(String[] args) {
        // Initialize database
        Database.getInstance();
        
        // Seed default admin account if it doesn't exist
        seedDefaultAdmin();
        
        // Seed some sample scrolls for guest view demonstration
        seedSampleScrolls();
        
        // Start the authentication UI
        // Guest view is now integrated as option 3 in the authentication menu
        ui.AuthUI authUI = new ui.AuthUI();
        authUI.start();
    }
    
    /**
     * Seeds the database with sample scrolls for demonstration purposes
     * This ensures the guest view has content to display
     */
    private static void seedSampleScrolls() {
        try {
            ScrollService svc = Bootstrap.scrollService();
            
            // Create diverse sample scrolls
            svc.upload("Introduction to Java", "alice", "text/plain", 
                "Java is a high-level, class-based, object-oriented programming language.".getBytes());
            
            svc.upload("Project Documentation", "bob", "application/pdf", 
                "This is a sample PDF document for the project.".getBytes());
            
            svc.upload("Meeting Notes - October", "alice", "text/plain", 
                "Meeting notes from October 2025. Discussed project timeline and deliverables.".getBytes());
            
            svc.upload("System Architecture", "charlie", "application/pdf", 
                "Architecture diagram and system design documentation.".getBytes());
            
            svc.upload("Quick Reference Guide", "alice", "text/plain", 
                "Quick reference for common commands and shortcuts.".getBytes());
            
            svc.upload("Budget Report Q4", "bob", "application/pdf", 
                "Financial report for the fourth quarter.".getBytes());
            
            svc.upload("Code Review Checklist", "charlie", "text/plain", 
                "Checklist items for conducting thorough code reviews.".getBytes());
            
            svc.upload("User Manual", "alice", "application/pdf", 
                "Comprehensive user manual for the application.".getBytes());
            
            System.out.println("✓ Sample scrolls seeded successfully for guest view.");
        } catch (Exception e) {
            System.out.println("Note: Could not seed sample scrolls (may already exist).");
        }
    }
    
    /**
     * Seeds a default admin user if no admin exists
     * This ensures there's always at least one admin account
     * Default credentials: username=admin, password=admin123
     */
    private static void seedDefaultAdmin() {
        try {
            UserRepository userRepo = new UserRepository();
            internal.models.schemas.User existingAdmin = userRepo.findByUsername("admin");
            
            if (existingAdmin == null) {
                // Create default admin account
                AuthService authService = new AuthServiceImpl();
                String adminId = userRepo.generateUserId();
                AuthResult result = authService.register(
                    adminId,
                    "admin",
                    "admin123",
                    "admin@vsas.system",
                    "0400000000",
                    "System Administrator",
                    "admin"
                );
                
                if (result.isSuccess()) {
                    System.out.println("✓ Default admin account created (username: admin, password: admin123)");
                } else {
                    System.out.println("Note: Could not create default admin account: " + result.getMessage());
                }
            }
        } catch (Exception e) {
            System.out.println("Note: Could not seed default admin (may already exist).");
        }
    }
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

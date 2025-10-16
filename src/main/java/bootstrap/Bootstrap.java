package bootstrap;

import scroll.service.ScrollService;
import storage.scroll.JsonScrollRepository;

public final class Bootstrap {
  private Bootstrap() {}

  //Build the ScrollService with the JSON-backed repo and ensure DB is initialised
  public static ScrollService scrollService() {
    // ensure the DB folder/files exist
    internal.database.Database.getInstance();
    return new ScrollService(new JsonScrollRepository());
  }
}

package internal.api;

import internal.query.JoinRequest;
import internal.query.Request;
import internal.query.Response;

public interface DatabaseRequests {
    
    public Response read(Request request);

    public Response write(Request request);

    public Response modify(Request request);

    public Response delete(Request request);

    public Response innerJoin(JoinRequest request);
}
    


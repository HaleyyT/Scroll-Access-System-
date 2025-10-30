package internal.api;

import internal.query.JoinRequest;
import internal.query.Request;
import internal.query.Response;

/**
 * Interface for database operations. See Database.java for implementation details.
 */
public interface DatabaseRequests {
    /**
     * Reads data from the database based on the provided Request.
     * <p>Supports two types of queries:
     * <ul>
     *   <li><b>Read by Filters:</b> Retrieve records matching specific attribute values</li>
     *   <li><b>Read All:</b> Retrieve all records from a table (SELECT * equivalent)</li>
     * </ul>
     * </p>
     * @param request The Request object containing table name and optional query parameters
     * @return Response object containing success status, message, and data (if found)
     */
    public Response read(Request request);

    /**
     * Inserts or updates a record in the specified table (upsert operation).
     * <p>Behavior:
     * <ul>
     *   <li>If no recordId provided: auto-generates a unique ID and creates a new record</li>
     *   <li>If recordId provided and exists: updates the existing record (partial update - only specified fields)</li>
     *   <li>If recordId provided but doesn't exist: creates a new record with that ID</li>
     *   <li>Persists the updated table JSON back to disk</li>
     * </ul>
     * </p>
     * @param request Request containing the target table, the record data, and an optional recordId
     * @return Response describing the outcome and, on success, the created/updated record
     */
    public Response write(Request request);

    /**
     * Updates an existing record in the specified table.
     * <p>Note: This method is an alias for write(Request) with a recordId. Performs upsert.</p>
     * @param request Request containing the target table, the recordId and the fields to update in data
     * @return Response describing the outcome and, on success, the updated record
     */
    public Response modify(Request request);

    /**
     * Deletes a record from the specified table.
     * <p>Behavior:
     * <ul>
     *   <li>Validates that the table exists and the record is present</li>
     *   <li>Removes the record from the table</li>
     *   <li>Persists the updated table JSON back to disk</li>
     *   <li><b>Cascading Delete:</b> When deleting a user, automatically deletes related passwords and scrolls</li>
     * </ul>
     * </p>
     * @param request Request containing the target table and recordId
     * @return Response describing the outcome of the deletion
     */
    public Response delete(Request request);

    /**
     * Performs an inner join between two tables.
     * <p>
     * Supports:
     * <ul>
     *   <li>Join condition (ON clause)</li>
     *   <li>Filtering on joined data (WHERE clause)</li>
     *   <li>Field selection (SELECT specific fields)</li>
     * </ul>
     * </p>
     * @param request The JoinRequest containing join parameters
     * @return Response object containing success status, message, and joined data
     */
    public Response innerJoin(JoinRequest request);
}
    


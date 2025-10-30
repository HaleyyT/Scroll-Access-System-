package scroll.service;

public class FileRow {
    public final String id;
    public final String title;
    public final String owner;
    public final long size;
    public final String mimeType;

    public FileRow(String id, String title, String owner, long size, String mimeType) {
        this.id = id;
        this.title = title;
        this.owner = owner;
        this.size = size;
        this.mimeType = mimeType;
    }

    public String[] toCells() {
        return new String[] {
            id,
            title,
            owner,
            String.valueOf(size),
            mimeType
        };
    }
}

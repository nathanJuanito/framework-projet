package util;

import jakarta.servlet.http.Part;

public class FileUpload {
    private String name;
    private String contentType;
    private long size;
    private byte[] content;

    public FileUpload() {
    }

    public FileUpload(Part part) throws Exception {
        this.name = part.getSubmittedFileName();
        this.contentType = part.getContentType();
        this.size = part.getSize();
        this.content = part.getInputStream().readAllBytes();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public byte[] getContent() {
        return content;
    }

    public void setContent(byte[] content) {
        this.content = content;
    }
}
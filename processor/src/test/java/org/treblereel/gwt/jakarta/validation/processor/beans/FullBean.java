package org.treblereel.gwt.jakarta.validation.processor.beans;

import jakarta.validation.constraints.*;
import org.treblereel.gwt.jakarta.validation.Validatable;

@Validatable
public class FullBean {
    @NotNull
    private String title;

    @Size(min = 1, max = 100)
    private String author;

    @Min(0)
    @Max(5000)
    private int pageCount;

    @Email
    private String contactEmail;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public int getPageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
}

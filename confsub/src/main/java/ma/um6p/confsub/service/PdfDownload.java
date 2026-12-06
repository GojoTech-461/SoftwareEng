package ma.um6p.confsub.service;

import org.springframework.core.io.Resource;

/**
 * A PDF to send to the browser, with the file name the user will see.
 */
public class PdfDownload {

    private final Resource resource;
    private final String fileName;

    public PdfDownload(Resource resource, String fileName) {
        this.resource = resource;
        this.fileName = fileName;
    }

    public Resource getResource() { return resource; }
    public String getFileName() { return fileName; }
}

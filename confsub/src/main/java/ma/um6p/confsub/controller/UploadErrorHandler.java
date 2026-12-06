package ma.um6p.confsub.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * When a file is bigger than the limit in application.properties,
 * go back to the previous page with a clear message instead of an error page.
 */
@ControllerAdvice
public class UploadErrorHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tooLarge(HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", "The PDF must be at most 10 MB.");
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/submissions/mine");
    }
}

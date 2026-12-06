package com.repup.web;

import com.repup.config.AppProperties;
import com.repup.repository.ExerciseRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * robots.txt and sitemap.xml (SPEC §11). Both are generated, so they always use the real
 * site address and the sitemap lists every exercise currently in the database.
 */
@RestController
public class SeoController {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private final AppProperties appProperties;
    private final ExerciseRepository exercises;

    public SeoController(AppProperties appProperties, ExerciseRepository exercises) {
        this.appProperties = appProperties;
        this.exercises = exercises;
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robots() {
        return """
                User-agent: *
                Allow: /
                Disallow: /app/
                Disallow: /api/
                Disallow: /admin

                Sitemap: %s/sitemap.xml
                """.formatted(appProperties.baseUrl());
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap() {
        String base = appProperties.baseUrl();
        StringBuilder xml = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                """);
        url(xml, base + "/", null);
        url(xml, base + "/exercises", null);
        for (ExerciseRepository.SitemapEntry e : exercises.findSitemapEntries()) {
            url(xml, base + "/exercises/" + e.getSlug(), DATE.format(e.getLastSyncedAt()));
        }
        return xml.append("</urlset>\n").toString();
    }

    private static void url(StringBuilder xml, String loc, String lastmod) {
        xml.append("  <url><loc>").append(HtmlUtils.htmlEscape(loc)).append("</loc>");
        if (lastmod != null) {
            xml.append("<lastmod>").append(lastmod).append("</lastmod>");
        }
        xml.append("</url>\n");
    }
}

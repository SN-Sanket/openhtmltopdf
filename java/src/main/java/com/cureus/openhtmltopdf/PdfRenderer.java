package com.cureus.openhtmltopdf;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import org.xml.sax.InputSource;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Deque;

public class PdfRenderer {

    private static final String FONT_FAMILY = "MyriadPro";

    private static final String LIGHT_FONT =
        "/fonts/myriadprolight.ttf";

    private static final String REGULAR_FONT =
        "/fonts/myriadproregular.ttf";

    private static final String SEMIBOLD_FONT =
        "/fonts/myriadprosemibold.ttf";

    private static final String BOLD_FONT =
        "/fonts/myriadprobold.ttf";

    private static final String HEADING_TAGS = "h1h2h3h4h5h6";

    private static final String BOOKMARK_ID_PREFIX = "ohtp-bookmark-";

    public static void main(String[] args) throws Exception {

        if (args.length != 2 && args.length != 3) {
            System.err.println(
                "Usage: PdfRenderer <input.html> <output.pdf> [base-uri]"
            );
            System.exit(1);
        }

        File htmlFile =
            new File(args[0]).getAbsoluteFile();

        File outputFile =
            new File(args[1]).getAbsoluteFile();

        if (!htmlFile.exists()) {
            throw new IllegalArgumentException(
                "HTML file not found: " +
                htmlFile.getAbsolutePath()
            );
        }

        File parentDirectory =
            htmlFile.getParentFile();

        if (parentDirectory == null) {
            throw new IllegalArgumentException(
                "Could not determine HTML parent directory"
            );
        }

        String html =
            Files.readString(
                htmlFile.toPath(),
                StandardCharsets.UTF_8
            );

        String baseUri;

        if (args.length == 3 && !args[2].isEmpty()) {
            // Explicit base: a URL (contains "://") is used as-is,
            // otherwise it is treated as a filesystem directory.
            baseUri = args[2].contains("://")
                ? args[2]
                : new File(args[2]).getAbsoluteFile().toURI().toString();
        } else {
            baseUri = parentDirectory.toURI().toString();
        }

        System.out.println(
            "Input HTML : " +
            htmlFile.getAbsolutePath()
        );

        System.out.println(
            "Output PDF : " +
            outputFile.getAbsolutePath()
        );

        System.out.println(
            "Base URI   : " +
            baseUri
        );

        System.out.println(
            "HTML size  : " +
            html.length()
        );

        File lightFont = extractFont(LIGHT_FONT);
        File regularFont = extractFont(REGULAR_FONT);
        File semiboldFont = extractFont(SEMIBOLD_FONT);
        File boldFont = extractFont(BOLD_FONT);

        System.out.println(
            "Light font     : " +
            lightFont.getAbsolutePath()
        );

        System.out.println(
            "Regular font   : " +
            regularFont.getAbsolutePath()
        );

        System.out.println(
            "Semibold font  : " +
            semiboldFont.getAbsolutePath()
        );

        System.out.println(
            "Bold font      : " +
            boldFont.getAbsolutePath()
        );

        try (
            OutputStream outputStream =
                new FileOutputStream(outputFile)
        ) {

            PdfRendererBuilder builder =
                new PdfRendererBuilder();

            useContent(builder, html, baseUri);

            // Embeds SVG supplied in the HTML (inline <svg> or <img src="*.svg">)
            // as vector graphics. Scripts and remote resource requests stay off,
            // so no SVG content is fetched from the network.
            builder
                .useSVGDrawer(
                    new BatikSVGDrawer(
                        BatikSVGDrawer.SvgScriptMode.SECURE,
                        BatikSVGDrawer.SvgExternalResourceMode.SECURE
                    )
                )

                .useFont(
                    lightFont,
                    FONT_FAMILY,
                    300,
                    PdfRendererBuilder.FontStyle.NORMAL,
                    true
                )

                .useFont(
                    regularFont,
                    FONT_FAMILY,
                    400,
                    PdfRendererBuilder.FontStyle.NORMAL,
                    true
                )

                .useFont(
                    semiboldFont,
                    FONT_FAMILY,
                    600,
                    PdfRendererBuilder.FontStyle.NORMAL,
                    true
                )

                .useFont(
                    boldFont,
                    FONT_FAMILY,
                    700,
                    PdfRendererBuilder.FontStyle.NORMAL,
                    true
                )

                .usePdfUaAccessibility(true)

                .toStream(outputStream);

            builder.run();
        }

        System.out.println(
            "PDF generated successfully."
        );
    }

    /**
     * Inserts a {@code <style>} element into {@code <head>} that makes
     * MyriadPro the default font. Author styles still take precedence.
     */
    static void addDefaultFont(Document document) {
        Element root = document.getDocumentElement();
        if (root == null) {
            return;
        }

        Element head = firstChildElement(root, "head");
        if (head == null) {
            return;
        }

        String ns = root.getNamespaceURI();
        Element style = createElement(document, ns, "style");
        style.setAttribute("type", "text/css");
        style.setTextContent(
            "html, body { font-family: " + FONT_FAMILY + "; }"
        );
        head.appendChild(style);
    }

    /**
     * Sets the document on the builder. When the HTML can be parsed, a
     * PDF outline (bookmarks) is generated from its h1-h6 headings.
     * Otherwise the HTML is handed to the renderer unchanged.
     */
    private static void useContent(
        PdfRendererBuilder builder,
        String html,
        String baseUri
    ) {
        Document document;

        try {
            DocumentBuilderFactory factory =
                DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setValidating(false);
            factory.setFeature(
                "http://apache.org/xml/features/nonvalidating/load-external-dtd",
                false
            );

            document = factory
                .newDocumentBuilder()
                .parse(new InputSource(new StringReader(html)));
        } catch (Exception e) {
            System.out.println(
                "Bookmarks  : skipped (HTML could not be parsed: " +
                e.getMessage() + ")"
            );
            builder.withHtmlContent(html, baseUri);
            return;
        }

        addDefaultFont(document);

        int count = addBookmarks(document);

        System.out.println(
            "Bookmarks  : " + count
        );

        builder.withW3cDocument(document, baseUri);
    }

    /**
     * Inserts a {@code <bookmarks>} element into {@code <head>} built from
     * the document's headings, nested by heading level. Headings without an
     * id receive a generated one so the bookmark has a destination.
     *
     * @return the number of bookmarks added (0 if none, or if the document
     *         already defines its own bookmarks)
     */
    static int addBookmarks(Document document) {
        Element root = document.getDocumentElement();
        if (root == null) {
            return 0;
        }

        Element head = firstChildElement(root, "head");
        if (head == null) {
            return 0;
        }

        if (firstChildElement(head, "bookmarks") != null) {
            return 0;
        }

        String ns = root.getNamespaceURI();
        Element bookmarks = createElement(document, ns, "bookmarks");

        Deque<Element> stack = new ArrayDeque<>();
        // Parallel stack of heading levels for the open entries.
        Deque<Integer> levels = new ArrayDeque<>();
        stack.push(bookmarks);
        levels.push(0);

        int count = 0;
        NodeList all = root.getElementsByTagName("*");

        for (int i = 0; i < all.getLength(); i++) {
            Element element = (Element) all.item(i);
            int level = headingLevel(element);
            if (level == 0) {
                continue;
            }

            String title = element.getTextContent()
                .replaceAll("\\s+", " ")
                .trim();
            if (title.isEmpty()) {
                continue;
            }

            String id = element.getAttribute("id");
            if (id.isEmpty()) {
                id = BOOKMARK_ID_PREFIX + count;
                element.setAttribute("id", id);
            }

            // Close entries at the same or deeper level.
            while (levels.peek() >= level) {
                stack.pop();
                levels.pop();
            }

            Element parent = stack.peek();
            Element entry = createElement(document, ns, "bookmark");
            entry.setAttribute("name", title);
            entry.setAttribute("href", "#" + id);
            parent.appendChild(entry);

            stack.push(entry);
            levels.push(level);
            count++;
        }

        if (count == 0) {
            return 0;
        }

        head.appendChild(bookmarks);
        return count;
    }

    private static int headingLevel(Element element) {
        String name = element.getLocalName() != null
            ? element.getLocalName()
            : element.getTagName();

        name = name.toLowerCase();

        if (name.length() != 2 || name.charAt(0) != 'h') {
            return 0;
        }

        int index = HEADING_TAGS.indexOf(name);
        return index < 0 ? 0 : index / 2 + 1;
    }

    private static Element firstChildElement(Element parent, String name) {
        for (Node node = parent.getFirstChild();
             node != null;
             node = node.getNextSibling()) {

            if (node instanceof Element) {
                Element child = (Element) node;
                String local = child.getLocalName() != null
                    ? child.getLocalName()
                    : child.getTagName();

                if (name.equalsIgnoreCase(local)) {
                    return child;
                }
            }
        }
        return null;
    }

    private static Element createElement(
        Document document,
        String namespace,
        String name
    ) {
        return namespace == null
            ? document.createElement(name)
            : document.createElementNS(namespace, name);
    }

    private static File extractFont(String resource)
        throws Exception {

        InputStream inputStream =
            PdfRenderer.class.getResourceAsStream(
                resource
            );

        if (inputStream == null) {
            throw new IllegalStateException(
                "Font resource not found: " +
                resource
            );
        }

        File fontFile =
            File.createTempFile(
                "openhtmltopdf-",
                ".ttf"
            );

        fontFile.deleteOnExit();

        System.out.println(
            "Extracting font: " +
            resource
        );

        try (
            InputStream input = inputStream;
            OutputStream output =
                new FileOutputStream(fontFile)
        ) {
            input.transferTo(output);
        }

        if (fontFile.length() == 0) {
            throw new IllegalStateException(
                "Extracted font is empty: " +
                resource
            );
        }

        return fontFile;
    }
}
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    /**
     * Fallback fonts for Indian languages and scripts. Each font is
     * registered under its own family name; the renderer uses them
     * automatically for any character that the primary font lacks.
     */
    private static final String[][] FALLBACK_FONTS = {
        // { resource, family }
        { "/fonts/NotoSansDevanagari-Regular.ttf", "Noto Sans Devanagari" }, // Hindi, Marathi, Nepali, Sanskrit, Konkani, Maithili, Dogri, Bodo
        { "/fonts/NotoSansBengali-Regular.ttf", "Noto Sans Bengali" },       // Bengali, Assamese
        { "/fonts/NotoSansGujarati-Regular.ttf", "Noto Sans Gujarati" },     // Gujarati
        { "/fonts/NotoSansGurmukhi-Regular.ttf", "Noto Sans Gurmukhi" },     // Punjabi
        { "/fonts/NotoSansOriya-Regular.ttf", "Noto Sans Oriya" },           // Odia
        { "/fonts/NotoSansTamil-Regular.ttf", "Noto Sans Tamil" },           // Tamil
        { "/fonts/NotoSansTelugu-Regular.ttf", "Noto Sans Telugu" },         // Telugu
        { "/fonts/NotoSansKannada-Regular.ttf", "Noto Sans Kannada" },       // Kannada
        { "/fonts/NotoSansMalayalam-Regular.ttf", "Noto Sans Malayalam" },   // Malayalam
        { "/fonts/NotoSansArabic-Regular.ttf", "Noto Sans Arabic" },         // Urdu, Sindhi, Kashmiri
        { "/fonts/NotoSansOlChiki-Regular.ttf", "Noto Sans Ol Chiki" },      // Santali
        { "/fonts/NotoSansMeeteiMayek-Regular.ttf", "Noto Sans Meetei Mayek" }, // Manipuri (Meitei)
        { "/fonts/NotoSans-Regular.ttf", "Noto Sans" }, // Greek, Cyrillic, extended Latin
        { "/fonts/NotoSansAdlam-Regular.ttf", "Noto Sans Adlam" },
        { "/fonts/NotoSansAnatolianhieroglyphs-Regular.ttf", "Noto Sans Anatolian Hieroglyphs" },
        { "/fonts/NotoSansArmenian-Regular.ttf", "Noto Sans Armenian" },
        { "/fonts/NotoSansAvestan-Regular.ttf", "Noto Sans Avestan" },
        { "/fonts/NotoSansBalinese-Regular.ttf", "Noto Sans Balinese" },
        { "/fonts/NotoSansBamum-Regular.ttf", "Noto Sans Bamum" },
        { "/fonts/NotoSansBassavah-Regular.ttf", "Noto Sans Bassa Vah" },
        { "/fonts/NotoSansBatak-Regular.ttf", "Noto Sans Batak" },
        { "/fonts/NotoSansBhaiksuki-Regular.ttf", "Noto Sans Bhaiksuki" },
        { "/fonts/NotoSansBrahmi-Regular.ttf", "Noto Sans Brahmi" },
        { "/fonts/NotoSansBuginese-Regular.ttf", "Noto Sans Buginese" },
        { "/fonts/NotoSansBuhid-Regular.ttf", "Noto Sans Buhid" },
        { "/fonts/NotoSansCanadianaboriginal-Regular.ttf", "Noto Sans Canadian Aboriginal" },
        { "/fonts/NotoSansCarian-Regular.ttf", "Noto Sans Carian" },
        { "/fonts/NotoSansCaucasianalbanian-Regular.ttf", "Noto Sans Caucasian Albanian" },
        { "/fonts/NotoSansChakma-Regular.ttf", "Noto Sans Chakma" },
        { "/fonts/NotoSansCham-Regular.ttf", "Noto Sans Cham" },
        { "/fonts/NotoSansCherokee-Regular.ttf", "Noto Sans Cherokee" },
        { "/fonts/NotoSansChorasmian-Regular.ttf", "Noto Sans Chorasmian" },
        { "/fonts/NotoSansCoptic-Regular.ttf", "Noto Sans Coptic" },
        { "/fonts/NotoSansCuneiform-Regular.ttf", "Noto Sans Cuneiform" },
        { "/fonts/NotoSansCypriot-Regular.ttf", "Noto Sans Cypriot" },
        { "/fonts/NotoSansDeseret-Regular.ttf", "Noto Sans Deseret" },
        { "/fonts/NotoSansDuployan-Regular.ttf", "Noto Sans Duployan" },
        { "/fonts/NotoSansEgyptianhieroglyphs-Regular.ttf", "Noto Sans Egyptian Hieroglyphs" },
        { "/fonts/NotoSansElbasan-Regular.ttf", "Noto Sans Elbasan" },
        { "/fonts/NotoSansElymaic-Regular.ttf", "Noto Sans Elymaic" },
        { "/fonts/NotoSansEthiopic-Regular.ttf", "Noto Sans Ethiopic" },
        { "/fonts/NotoSansGeorgian-Regular.ttf", "Noto Sans Georgian" },
        { "/fonts/NotoSansGlagolitic-Regular.ttf", "Noto Sans Glagolitic" },
        { "/fonts/NotoSansGothic-Regular.ttf", "Noto Sans Gothic" },
        { "/fonts/NotoSansGrantha-Regular.ttf", "Noto Sans Grantha" },
        { "/fonts/NotoSansGunjalagondi-Regular.ttf", "Noto Sans Gunjala Gondi" },
        { "/fonts/NotoSansHanifirohingya-Regular.ttf", "Noto Sans Hanifi Rohingya" },
        { "/fonts/NotoSansHanunoo-Regular.ttf", "Noto Sans Hanunoo" },
        { "/fonts/NotoSansHatran-Regular.ttf", "Noto Sans Hatran" },
        { "/fonts/NotoSansHebrew-Regular.ttf", "Noto Sans Hebrew" },
        { "/fonts/NotoSansImperialaramaic-Regular.ttf", "Noto Sans Imperial Aramaic" },
        { "/fonts/NotoSansIndicsiyaqnumbers-Regular.ttf", "Noto Sans Indic Siyaq Numbers" },
        { "/fonts/NotoSansInscriptionalpahlavi-Regular.ttf", "Noto Sans Inscriptional Pahlavi" },
        { "/fonts/NotoSansInscriptionalparthian-Regular.ttf", "Noto Sans Inscriptional Parthian" },
        { "/fonts/NotoSansJP-Regular.ttf", "Noto Sans JP" },
        { "/fonts/NotoSansJavanese-Regular.ttf", "Noto Sans Javanese" },
        { "/fonts/NotoSansKR-Regular.ttf", "Noto Sans KR" },
        { "/fonts/NotoSansKaithi-Regular.ttf", "Noto Sans Kaithi" },
        { "/fonts/NotoSansKawi-Regular.ttf", "Noto Sans Kawi" },
        { "/fonts/NotoSansKayahli-Regular.ttf", "Noto Sans Kayah Li" },
        { "/fonts/NotoSansKharoshthi-Regular.ttf", "Noto Sans Kharoshthi" },
        { "/fonts/NotoSansKhmer-Regular.ttf", "Noto Sans Khmer" },
        { "/fonts/NotoSansKhojki-Regular.ttf", "Noto Sans Khojki" },
        { "/fonts/NotoSansKhudawadi-Regular.ttf", "Noto Sans Khudawadi" },
        { "/fonts/NotoSansLao-Regular.ttf", "Noto Sans Lao" },
        { "/fonts/NotoSansLepcha-Regular.ttf", "Noto Sans Lepcha" },
        { "/fonts/NotoSansLimbu-Regular.ttf", "Noto Sans Limbu" },
        { "/fonts/NotoSansLineara-Regular.ttf", "Noto Sans Linear A" },
        { "/fonts/NotoSansLinearb-Regular.ttf", "Noto Sans Linear B" },
        { "/fonts/NotoSansLisu-Regular.ttf", "Noto Sans Lisu" },
        { "/fonts/NotoSansLycian-Regular.ttf", "Noto Sans Lycian" },
        { "/fonts/NotoSansLydian-Regular.ttf", "Noto Sans Lydian" },
        { "/fonts/NotoSansMahajani-Regular.ttf", "Noto Sans Mahajani" },
        { "/fonts/NotoSansMandaic-Regular.ttf", "Noto Sans Mandaic" },
        { "/fonts/NotoSansManichaean-Regular.ttf", "Noto Sans Manichaean" },
        { "/fonts/NotoSansMasaramgondi-Regular.ttf", "Noto Sans Masaram Gondi" },
        { "/fonts/NotoSansMayannumerals-Regular.ttf", "Noto Sans Mayan Numerals" },
        { "/fonts/NotoSansMedefaidrin-Regular.ttf", "Noto Sans Medefaidrin" },
        { "/fonts/NotoSansMeroitic-Regular.ttf", "Noto Sans Meroitic" },
        { "/fonts/NotoSansMiao-Regular.ttf", "Noto Sans Miao" },
        { "/fonts/NotoSansModi-Regular.ttf", "Noto Sans Modi" },
        { "/fonts/NotoSansMongolian-Regular.ttf", "Noto Sans Mongolian" },
        { "/fonts/NotoSansMro-Regular.ttf", "Noto Sans Mro" },
        { "/fonts/NotoSansMultani-Regular.ttf", "Noto Sans Multani" },
        { "/fonts/NotoSansMyanmar-Regular.ttf", "Noto Sans Myanmar" },
        { "/fonts/NotoSansNabataean-Regular.ttf", "Noto Sans Nabataean" },
        { "/fonts/NotoSansNagmundari-Regular.ttf", "Noto Sans Nag Mundari" },
        { "/fonts/NotoSansNandinagari-Regular.ttf", "Noto Sans Nandinagari" },
        { "/fonts/NotoSansNewa-Regular.ttf", "Noto Sans Newa" },
        { "/fonts/NotoSansNewtailue-Regular.ttf", "Noto Sans New Tai Lue" },
        { "/fonts/NotoSansNko-Regular.ttf", "Noto Sans NKo" },
        { "/fonts/NotoSansNushu-Regular.ttf", "Noto Sans Nushu" },
        { "/fonts/NotoSansOgham-Regular.ttf", "Noto Sans Ogham" },
        { "/fonts/NotoSansOldhungarian-Regular.ttf", "Noto Sans Old Hungarian" },
        { "/fonts/NotoSansOlditalic-Regular.ttf", "Noto Sans Old Italic" },
        { "/fonts/NotoSansOldnortharabian-Regular.ttf", "Noto Sans Old North Arabian" },
        { "/fonts/NotoSansOldpermic-Regular.ttf", "Noto Sans Old Permic" },
        { "/fonts/NotoSansOldpersian-Regular.ttf", "Noto Sans Old Persian" },
        { "/fonts/NotoSansOldsogdian-Regular.ttf", "Noto Sans Old Sogdian" },
        { "/fonts/NotoSansOldsoutharabian-Regular.ttf", "Noto Sans Old South Arabian" },
        { "/fonts/NotoSansOldturkic-Regular.ttf", "Noto Sans Old Turkic" },
        { "/fonts/NotoSansOsage-Regular.ttf", "Noto Sans Osage" },
        { "/fonts/NotoSansOsmanya-Regular.ttf", "Noto Sans Osmanya" },
        { "/fonts/NotoSansPahawhhmong-Regular.ttf", "Noto Sans Pahawh Hmong" },
        { "/fonts/NotoSansPalmyrene-Regular.ttf", "Noto Sans Palmyrene" },
        { "/fonts/NotoSansPaucinhau-Regular.ttf", "Noto Sans Pau Cin Hau" },
        { "/fonts/NotoSansPhagspa-Regular.ttf", "Noto Sans Phags Pa" },
        { "/fonts/NotoSansPhoenician-Regular.ttf", "Noto Sans Phoenician" },
        { "/fonts/NotoSansPsalterpahlavi-Regular.ttf", "Noto Sans Psalter Pahlavi" },
        { "/fonts/NotoSansRejang-Regular.ttf", "Noto Sans Rejang" },
        { "/fonts/NotoSansRunic-Regular.ttf", "Noto Sans Runic" },
        { "/fonts/NotoSansSC-Regular.ttf", "Noto Sans SC" },
        { "/fonts/NotoSansSamaritan-Regular.ttf", "Noto Sans Samaritan" },
        { "/fonts/NotoSansSaurashtra-Regular.ttf", "Noto Sans Saurashtra" },
        { "/fonts/NotoSansSharada-Regular.ttf", "Noto Sans Sharada" },
        { "/fonts/NotoSansShavian-Regular.ttf", "Noto Sans Shavian" },
        { "/fonts/NotoSansSiddham-Regular.ttf", "Noto Sans Siddham" },
        { "/fonts/NotoSansSignwriting-Regular.ttf", "Noto Sans SignWriting" },
        { "/fonts/NotoSansSinhala-Regular.ttf", "Noto Sans Sinhala" },
        { "/fonts/NotoSansSogdian-Regular.ttf", "Noto Sans Sogdian" },
        { "/fonts/NotoSansSorasompeng-Regular.ttf", "Noto Sans Sora Sompeng" },
        { "/fonts/NotoSansSoyombo-Regular.ttf", "Noto Sans Soyombo" },
        { "/fonts/NotoSansSundanese-Regular.ttf", "Noto Sans Sundanese" },
        { "/fonts/NotoSansSunuwar-Regular.ttf", "Noto Sans Sunuwar" },
        { "/fonts/NotoSansSylotinagri-Regular.ttf", "Noto Sans Syloti Nagri" },
        { "/fonts/NotoSansSyriac-Regular.ttf", "Noto Sans Syriac" },
        { "/fonts/NotoSansTC-Regular.ttf", "Noto Sans TC" },
        { "/fonts/NotoSansTagalog-Regular.ttf", "Noto Sans Tagalog" },
        { "/fonts/NotoSansTagbanwa-Regular.ttf", "Noto Sans Tagbanwa" },
        { "/fonts/NotoSansTaile-Regular.ttf", "Noto Sans Tai Le" },
        { "/fonts/NotoSansTaitham-Regular.ttf", "Noto Sans Tai Tham" },
        { "/fonts/NotoSansTaiviet-Regular.ttf", "Noto Sans Tai Viet" },
        { "/fonts/NotoSansTakri-Regular.ttf", "Noto Sans Takri" },
        { "/fonts/NotoSansTangsa-Regular.ttf", "Noto Sans Tangsa" },
        { "/fonts/NotoSansThaana-Regular.ttf", "Noto Sans Thaana" },
        { "/fonts/NotoSansThai-Regular.ttf", "Noto Sans Thai" },
        { "/fonts/NotoSansTifinagh-Regular.ttf", "Noto Sans Tifinagh" },
        { "/fonts/NotoSansTirhuta-Regular.ttf", "Noto Sans Tirhuta" },
        { "/fonts/NotoSansUgaritic-Regular.ttf", "Noto Sans Ugaritic" },
        { "/fonts/NotoSansVai-Regular.ttf", "Noto Sans Vai" },
        { "/fonts/NotoSansVithkuqi-Regular.ttf", "Noto Sans Vithkuqi" },
        { "/fonts/NotoSansWancho-Regular.ttf", "Noto Sans Wancho" },
        { "/fonts/NotoSansWarangciti-Regular.ttf", "Noto Sans Warang Citi" },
        { "/fonts/NotoSansYi-Regular.ttf", "Noto Sans Yi" },
        { "/fonts/NotoSansZanabazarsquare-Regular.ttf", "Noto Sans Zanabazar Square" },
    };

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

            registerFallbackFonts(builder);

            builder.run();
        }

        System.out.println(
            "PDF generated successfully."
        );
    }

    /**
     * Registers the Indian-script fallback fonts with the builder.
     */
    private static void registerFallbackFonts(PdfRendererBuilder builder)
        throws Exception {

        for (String[] font : FALLBACK_FONTS) {
            File file = extractFont(font[0]);

            System.out.println(
                "Fallback font : " + font[1]
            );

            builder.useFont(
                file,
                font[1],
                400,
                PdfRendererBuilder.FontStyle.NORMAL,
                true
            );
        }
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

        addFallbackFontFamilies(document);

        builder.withW3cDocument(document, baseUri);
    }

    /**
     * Makes every font declaration in the document fall back to the
     * Indian-script fonts. A base rule for html/body is added, and the
     * fallback families are appended to each existing font-family
     * declaration (in style elements and style attributes), so text in
     * any supported script renders without the author listing the fonts.
     */
    static void addFallbackFontFamilies(Document document) {
        StringBuilder list = new StringBuilder(
            "\"" + FONT_FAMILY + "\""
        );
        for (String[] font : FALLBACK_FONTS) {
            list.append(", \"").append(font[1]).append('"');
        }
        String families = list.toString();

        Element root = document.getDocumentElement();
        if (root == null) {
            return;
        }

        NodeList styles = root.getElementsByTagName("*");
        for (int i = 0; i < styles.getLength(); i++) {
            Element element = (Element) styles.item(i);
            String local = element.getLocalName() != null
                ? element.getLocalName()
                : element.getTagName();

            if (local.equalsIgnoreCase("style")) {
                element.setTextContent(
                    appendFontFamilies(element.getTextContent(), families)
                );
            }

            if (element.hasAttribute("style")) {
                element.setAttribute(
                    "style",
                    appendFontFamilies(
                        element.getAttribute("style"), families
                    )
                );
            }
        }

        Element head = firstChildElement(root, "head");
        if (head != null) {
            Element style = createElement(
                document, root.getNamespaceURI(), "style"
            );
            style.setTextContent(
                "html, body { font-family: " + families + "; }"
            );
            head.insertBefore(style, head.getFirstChild());
        }
    }

    private static final Pattern FONT_FAMILY_DECLARATION =
        Pattern.compile("(font-family\\s*:)([^;}!]*)(!\\s*important)?");

    /**
     * Appends the fallback families to each font-family declaration in
     * the given CSS text.
     */
    static String appendFontFamilies(String css, String families) {
        Matcher matcher = FONT_FAMILY_DECLARATION.matcher(css);
        StringBuilder out = new StringBuilder();

        while (matcher.find()) {
            String value = matcher.group(2).trim();
            String important = matcher.group(3) == null
                ? ""
                : " " + matcher.group(3);

            String replacement = matcher.group(1) + " " + value + ", " +
                families + important;

            matcher.appendReplacement(
                out, Matcher.quoteReplacement(replacement)
            );
        }
        matcher.appendTail(out);

        return out.toString();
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
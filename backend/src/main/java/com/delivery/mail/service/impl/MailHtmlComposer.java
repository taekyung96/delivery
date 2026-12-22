package com.delivery.mail.service.impl;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 에디터가 보낸 메일 본문을 정화하고 메일용 스타일·바깥 틀·텍스트 본문을 만든다 (ADR 0025).
 * 결과를 다시 넣어도 같은 결과가 나온다.
 */
final class MailHtmlComposer {

    /**
     * @param html     바깥 틀까지 감싼 HTML 본문
     * @param text     텍스트 본문
     * @param buttonOk {setupUrl} 버튼(글자 있음)이 있는지
     */
    record Composed(String html, String text, boolean buttonOk) {
    }

    static final String SETUP_URL = "{setupUrl}";
    private static final String WRAPPER_STYLE = "font-family: -apple-system, Helvetica, Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px 24px; color: #1a1a1a;";
    private static final String PARAGRAPH_STYLE = "margin: 0 0 12px; font-size: 16px; line-height: 1.6;";
    private static final String SMALL_STYLE = "margin: 0 0 8px; font-size: 14px; line-height: 1.6; color: #555555;";
    private static final String ITEM_STYLE = "margin: 0; font-size: 16px; line-height: 1.6;";
    private static final String SMALL_ITEM_STYLE = "margin: 0; font-size: 14px; line-height: 1.6; color: #555555;";
    private static final String BUTTON_PARAGRAPH_STYLE = "margin: 32px 0;";
    private static final String BUTTON_STYLE = "display: inline-block; background-color: #1F5FE0; color: #ffffff; text-decoration: none; font-size: 16px; font-weight: bold; padding: 14px 32px; border-radius: 8px;";
    private static final String LINK_STYLE = "color: #1F5FE0; text-decoration: underline;";
    private static final String HEADING_STYLE = "margin: 0 0 16px; font-size: 22px; line-height: 1.4;";
    private static final String LIST_STYLE = "margin: 0 0 12px; padding-left: 24px; font-size: 16px; line-height: 1.6;";

    private static final Pattern ALIGN = Pattern.compile("text-align\\s*:\\s*(left|center)", Pattern.CASE_INSENSITIVE);
    private static final Pattern WEB_LINK = Pattern.compile("(?i)^https?://.+");

    /** 허용 목록. 목록에 없는 태그는 글자만 남고(script·style은 내용까지 제거), 속성은 지워진다. */
    private static final Safelist SAFELIST = new Safelist()
            .addTags("p", "h2", "strong", "em", "u", "ul", "ol", "li", "br", "a")
            .addAttributes("p", "data-size", "style")
            .addAttributes("h2", "style")
            .addAttributes("a", "href", "data-mail-button", "style");

    private MailHtmlComposer() {
    }

    static Composed compose(String bodyHtml) {
        Document document = new Cleaner(SAFELIST).clean(Jsoup.parseBodyFragment(bodyHtml));
        document.outputSettings().prettyPrint(false);
        Element body = document.body();

        boolean buttonOk = false;
        for (Element link : body.select("a")) {
            String href = link.attr("href").trim();
            if (!href.equals(SETUP_URL) && !WEB_LINK.matcher(href).matches()) {
                link.unwrap();
                continue;
            }
            link.attr("href", href);
            if (link.hasAttr("data-mail-button") && href.equals(SETUP_URL)) {
                link.attr("style", BUTTON_STYLE);
                buttonOk |= !link.text().isBlank();
            } else {
                link.removeAttr("data-mail-button");
                link.attr("style", LINK_STYLE);
            }
        }
        for (Element element : body.select("p, h2, ul, ol")) {
            Matcher align = ALIGN.matcher(element.attr("style"));
            String alignStyle = align.find() ? " text-align: " + align.group(1).toLowerCase() + ";" : "";
            element.attr("style", baseStyle(element) + alignStyle);
            if (element.hasAttr("data-size") && !element.attr("data-size").equals("small")) {
                element.removeAttr("data-size");
            }
        }
        String html = "<div style=\"" + WRAPPER_STYLE + "\">" + body.html() + "</div>";
        StringBuilder text = new StringBuilder();
        appendText(body, text);
        return new Composed(html, text.toString().replaceAll("\n{3,}", "\n\n").strip(), buttonOk);
    }

    private static String baseStyle(Element element) {
        switch (element.tagName()) {
            case "h2":
                return HEADING_STYLE;
            case "ul", "ol":
                return LIST_STYLE;
            default:
        }
        boolean small = element.attr("data-size").equals("small");
        if (element.parent() != null && element.parent().tagName().equals("li")) {
            return small ? SMALL_ITEM_STYLE : ITEM_STYLE;
        }
        if (element.selectFirst("a[data-mail-button]") != null) {
            return BUTTON_PARAGRAPH_STYLE;
        }
        return small ? SMALL_STYLE : PARAGRAPH_STYLE;
    }

    /** 문단 사이는 빈 줄, 목록 항목은 한 줄, 링크·버튼은 "글자\n주소"로 옮긴다. */
    private static void appendText(Node node, StringBuilder out) {
        for (Node child : node.childNodes()) {
            if (child instanceof TextNode textNode) {
                out.append(textNode.getWholeText());
                continue;
            }
            if (!(child instanceof Element element)) {
                continue;
            }
            switch (element.tagName()) {
                case "br" -> out.append('\n');
                case "a" -> {
                    String href = element.attr("href");
                    int start = out.length();
                    appendText(element, out);
                    if (!out.substring(start).equals(href)) {
                        out.append('\n').append(href);
                    }
                }
                case "li" -> {
                    out.append("- ");
                    StringBuilder item = new StringBuilder();
                    appendText(element, item);
                    out.append(item.toString().strip()).append('\n');
                }
                case "p", "h2" -> {
                    appendText(element, out);
                    out.append("\n\n");
                }
                case "ul", "ol" -> {
                    appendText(element, out);
                    out.append('\n');
                }
                default -> appendText(element, out);
            }
        }
    }
}

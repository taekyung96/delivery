package com.delivery.global.util;

import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 에디터 본문(메일·공지)을 정화할 때 함께 쓰는 허용 목록과 검사.
 */
public final class HtmlUtils {

    private static final Pattern ALIGN = Pattern.compile("text-align\\s*:\\s*(left|center)", Pattern.CASE_INSENSITIVE);
    private static final Pattern WEB_LINK = Pattern.compile("(?i)^https?://.+");

    private HtmlUtils() {
    }

    /** 허용 목록. 목록에 없는 태그는 글자만 남고(script·style은 내용까지 제거), 속성은 지워진다. */
    public static Safelist editorSafelist() {
        return new Safelist()
                .addTags("p", "h2", "strong", "em", "u", "ul", "ol", "li", "br", "a")
                .addAttributes("p", "style")
                .addAttributes("h2", "style")
                .addAttributes("a", "href");
    }

    /** http(s) 주소인지 확인한다. */
    public static boolean isWebLink(String href) {
        return WEB_LINK.matcher(href).matches();
    }

    /** 요소의 style에서 글자 정렬만 꺼낸다. 없으면 null. */
    public static String textAlignOf(Element element) {
        Matcher align = ALIGN.matcher(element.attr("style"));
        return align.find() ? "text-align: " + align.group(1).toLowerCase(Locale.ROOT) + ";" : null;
    }
}

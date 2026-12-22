package com.delivery.notice.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.HtmlUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Cleaner;

/** 공지 본문 정화. 화면은 이 결과를 그대로 HTML로 그린다. */
final class NoticeHtmlSanitizer {

    private NoticeHtmlSanitizer() {
    }

    /**
     * 허용 태그만 남기고 링크는 http(s)만 새 창으로 연다. 글자가 남지 않으면 INVALID_INPUT.
     */
    static String sanitize(String bodyHtml) {
        Document document = new Cleaner(HtmlUtils.editorSafelist()).clean(Jsoup.parseBodyFragment(bodyHtml));
        document.outputSettings().prettyPrint(false);
        Element body = document.body();
        for (Element link : body.select("a")) {
            String href = link.attr("href").trim();
            if (!HtmlUtils.isWebLink(href)) {
                link.unwrap();
                continue;
            }
            link.attr("href", href).attr("target", "_blank").attr("rel", "noopener noreferrer");
        }
        for (Element element : body.select("p, h2")) {
            String align = HtmlUtils.textAlignOf(element);
            if (align == null) {
                element.removeAttr("style");
            } else {
                element.attr("style", align);
            }
        }
        if (body.text().isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "내용을 입력해 주세요");
        }
        return body.html();
    }
}

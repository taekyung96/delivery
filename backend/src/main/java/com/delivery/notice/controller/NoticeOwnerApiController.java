package com.delivery.notice.controller;

import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.PageResponseVo;
import com.delivery.notice.service.NoticeService;
import com.delivery.notice.vo.NoticeOwnerResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 사장님 공지·이벤트 API. 조회 전용. */
@RestController
@RequestMapping("/api/owner/notices")
@RequiredArgsConstructor
public class NoticeOwnerApiController {

    private final NoticeService noticeService;

    @GetMapping
    public ApiResponse<PageResponseVo<NoticeOwnerResponseVo, Void>> list(@RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(noticeService.listForOwner(page));
    }

    @GetMapping("/popups")
    public ApiResponse<List<NoticeOwnerResponseVo>> popups() {
        return ApiResponse.success(noticeService.popupsForOwner());
    }
}

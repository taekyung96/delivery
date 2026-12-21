package com.delivery.code;

import com.delivery.support.TestTags;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 공용 코드 조회 API(ADR 0005)를 비로그인으로 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class CodeApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getCodes_storeCategory_returnsSeededCodes_inSortOrder_withoutLogin() throws Exception {
        mockMvc.perform(get("/api/codes/STORE_CATEGORY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(8))
                .andExpect(jsonPath("$.data[0].code").value("KOREAN"))
                .andExpect(jsonPath("$.data[0].codeName").value("한식"))
                .andExpect(jsonPath("$.data[1].code").value("CHICKEN"));
    }

    @Test
    void getCodes_unknownGroup_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/codes/NOT_A_GROUP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }
}

package com.delivery.adminrole.vo;

import com.delivery.adminrole.security.AdminMenu;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AdminMenuOrderRequestVo(@NotEmpty List<@NotNull @Valid Group> groups) {

    public record Group(@NotNull String groupCode, @NotNull List<@NotNull AdminMenu> menuCodes) {
    }
}

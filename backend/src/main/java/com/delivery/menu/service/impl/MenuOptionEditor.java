package com.delivery.menu.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.menu.entity.MenuOptionEntity;
import com.delivery.menu.entity.MenuOptionGroupEntity;
import com.delivery.menu.repository.MenuOptionGroupRepository;
import com.delivery.menu.repository.MenuOptionRepository;
import com.delivery.menu.vo.MenuOptionGroupResponseVo;
import com.delivery.menu.vo.MenuOptionResponseVo;
import com.delivery.menu.vo.MenuSaveRequestVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 메뉴 옵션 조회·저장 (ADR 0030). 메뉴 소유 확인과 잠금, 트랜잭션은 MenuServiceImpl이 맡는다.
 */
@Component
@RequiredArgsConstructor
class MenuOptionEditor {

    private static final int NAME_MAX_LENGTH = 30;

    private final MenuOptionGroupRepository groupRepository;
    private final MenuOptionRepository optionRepository;

    Map<Long, List<MenuOptionGroupResponseVo>> findByMenuIds(List<Long> menuIds) {
        return groupRepository.findByMenuIdsWithOptions(menuIds).stream()
                .collect(Collectors.groupingBy(MenuOptionGroupEntity::getMenuId,
                        Collectors.mapping(MenuOptionGroupResponseVo::from, Collectors.toList())));
    }

    /** 메뉴의 옵션 전체를 요청대로 맞춘다. ID가 있으면 수정, 없으면 추가, 빠진 것은 삭제. */
    void replace(Long menuId, List<MenuSaveRequestVo.OptionGroup> requests) {
        Map<Long, MenuOptionGroupEntity> existing = groupRepository.findByMenuIdsWithOptions(List.of(menuId)).stream()
                .collect(Collectors.toMap(MenuOptionGroupEntity::getMenuOptionGroupId, Function.identity()));
        Set<String> groupNames = new HashSet<>();
        Set<Long> keptGroupIds = new HashSet<>();
        List<MenuOptionGroupEntity> added = new ArrayList<>();

        for (int i = 0; i < requests.size(); i++) {
            MenuSaveRequestVo.OptionGroup request = requests.get(i);
            String groupName = requireName(request.optionGroupName(), groupNames, "옵션");
            if (request.maxSelectCount() > request.options().size()) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "최대 선택 수는 선택지 수를 넘을 수 없어요");
            }
            MenuOptionGroupEntity group = request.menuOptionGroupId() == null
                    ? MenuOptionGroupEntity.create(menuId)
                    : existing.get(request.menuOptionGroupId());
            // 이 메뉴에 없는 ID거나 같은 ID가 두 번 왔다
            if (group == null || (request.menuOptionGroupId() != null && !keptGroupIds.add(request.menuOptionGroupId()))) {
                throw new BusinessException(ErrorCode.MENU_LIST_CHANGED);
            }
            group.update(groupName, request.required(), request.maxSelectCount(), i);
            replaceOptions(group, request.options());
            if (request.menuOptionGroupId() == null) {
                added.add(group);
            }
        }
        existing.values().stream()
                .filter(group -> !keptGroupIds.contains(group.getMenuOptionGroupId()))
                .forEach(groupRepository::delete);
        groupRepository.saveAll(added);
    }

    Long findMenuId(Long menuOptionId) {
        return optionRepository.findMenuId(menuOptionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_NOT_FOUND));
    }

    MenuOptionResponseVo changeSoldOut(Long menuOptionId, boolean soldOut) {
        MenuOptionEntity option = optionRepository.findById(menuOptionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MENU_NOT_FOUND));
        option.changeSoldOut(soldOut);
        return MenuOptionResponseVo.from(option);
    }

    private void replaceOptions(MenuOptionGroupEntity group, List<MenuSaveRequestVo.Option> requests) {
        // 다른 그룹의 선택지 ID는 여기 없으므로 거부된다
        Map<Long, MenuOptionEntity> existing = group.getOptions().stream()
                .collect(Collectors.toMap(MenuOptionEntity::getMenuOptionId, Function.identity()));
        Set<String> names = new HashSet<>();
        List<MenuOptionEntity> next = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            MenuSaveRequestVo.Option request = requests.get(i);
            String optionName = requireName(request.optionName(), names, "선택지");
            MenuOptionEntity option = request.menuOptionId() == null
                    ? MenuOptionEntity.create(group)
                    : existing.remove(request.menuOptionId());
            if (option == null) {
                throw new BusinessException(ErrorCode.MENU_LIST_CHANGED);
            }
            option.update(optionName, request.extraAmount(), i);
            next.add(option);
        }
        group.replaceOptions(next);
    }

    /** 앞뒤 공백을 지우고 1~30자인지, 같은 묶음 안에서 겹치지 않는지 확인한다. */
    private static String requireName(String rawName, Set<String> used, String target) {
        String name = rawName.trim();
        if (name.isEmpty() || name.length() > NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, target + " 이름은 1~30자로 입력해 주세요");
        }
        if (!used.add(name)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, target + " 이름이 겹쳐요");
        }
        return name;
    }
}

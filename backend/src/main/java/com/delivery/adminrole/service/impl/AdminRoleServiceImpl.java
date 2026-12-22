package com.delivery.adminrole.service.impl;

import com.delivery.adminrole.entity.AdminMenuEntity;
import com.delivery.adminrole.entity.AdminMenuGroupEntity;
import com.delivery.adminrole.entity.AdminRoleEntity;
import com.delivery.adminrole.mapper.AdminRoleMapper;
import com.delivery.adminrole.repository.AdminMenuGroupRepository;
import com.delivery.adminrole.repository.AdminMenuRepository;
import com.delivery.adminrole.repository.AdminRoleRepository;
import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.vo.AdminAccessRowVo;
import com.delivery.adminrole.vo.AdminMenuGroupResponseVo;
import com.delivery.adminrole.vo.AdminMenuOrderRequestVo;
import com.delivery.adminrole.vo.AdminMenuUpdateRequestVo;
import com.delivery.adminrole.vo.AdminMyMenuResponseVo;
import com.delivery.adminrole.vo.AdminRoleListResponseVo;
import com.delivery.adminrole.vo.AdminRoleSaveRequestVo;
import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 권한·메뉴 구현. 바꾸는 작업은 모두 마스터 권한 행을 먼저 잠가 한 번에 하나씩 처리한다 (ADR 0037).
 */
@Service
@RequiredArgsConstructor
public class AdminRoleServiceImpl implements AdminRoleService {

    private final AdminRoleRepository roleRepository;
    private final AdminMenuRepository menuRepository;
    private final AdminMenuGroupRepository groupRepository;
    private final AdminRoleMapper roleMapper;
    private final AdminAuditService adminAuditService;

    @Override
    @Transactional(readOnly = true)
    public Optional<AdminAccess> findAccess(Long userId) {
        List<AdminAccessRowVo> rows = roleMapper.findAccess(userId);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        Set<AdminMenu> menus = rows.stream()
                .map(AdminAccessRowVo::menuCode)
                .filter(Objects::nonNull)
                .map(AdminMenu::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(AdminMenu.class)));
        AdminAccessRowVo first = rows.getFirst();
        return Optional.of(new AdminAccess(userId, first.roleId(), first.roleName(), first.roleLevel(),
                first.master(), menus));
    }

    @Override
    @Transactional(readOnly = true)
    public Long masterRoleId() {
        return roleRepository.findMasterId();
    }

    @Override
    @Transactional
    public AdminAccess lockAndRequire(Long userId, AdminMenu menu) {
        roleRepository.lockMaster();
        AdminAccess actor = findAccess(userId).orElseThrow(() -> new BusinessException(ErrorCode.FORBIDDEN));
        if (!actor.canUse(menu)) {
            throw new BusinessException(ErrorCode.MENU_FORBIDDEN);
        }
        return actor;
    }

    @Override
    @Transactional(readOnly = true)
    public void requireAssignable(AdminAccess actor, Long roleId) {
        AdminRoleEntity role = requireManageableRole(actor, roleId);
        // 더 낮은 권한의 계정을 만들거나 옮겨서 내가 못 쓰는 메뉴를 얻지 못하게 한다
        if (!actor.master() && !grantsOf(actor).containsAll(role.getMenuCodes())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "내가 쓸 수 없는 메뉴가 있는 권한은 줄 수 없어요");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void requireManageable(AdminAccess actor, Long roleId) {
        requireManageableRole(actor, roleId);
    }

    @Override
    @Transactional(readOnly = true)
    public String roleName(Long roleId) {
        return roleRepository.findById(roleId).map(AdminRoleEntity::getRoleName)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminRoleListResponseVo listRoles(AdminAccess me) {
        Set<AdminMenu> grants = grantsOf(me);
        List<AdminRoleListResponseVo.Role> roles = roleRepository.findAll(Sort.by("roleLevel", "adminRoleId"))
                .stream()
                .filter(role -> me.scope().canSee(role.getAdminRoleId(), role.getRoleLevel()))
                .map(role -> {
                    boolean manageable = me.scope().canManage(role.getRoleLevel());
                    return new AdminRoleListResponseVo.Role(role.getAdminRoleId(), role.getRoleName(),
                            role.getRoleLevel(), role.isMaster(), roleMapper.countByRole(role.getAdminRoleId()),
                            Set.copyOf(role.getMenuCodes()), manageable && !role.isMaster(),
                            manageable && (me.master() || grants.containsAll(role.getMenuCodes())));
                })
                .toList();
        Map<String, List<AdminMenuEntity>> menus = menusByGroup();
        List<AdminRoleListResponseVo.MenuGroup> groups = groupRepository.findAllByOrderByDisplayOrder().stream()
                .map(group -> new AdminRoleListResponseVo.MenuGroup(group.getMenuGroupName(),
                        menus.getOrDefault(group.getMenuGroupCode(), List.of()).stream()
                                .map(menu -> new AdminRoleListResponseVo.Menu(menu.getMenuCode(), menu.getMenuName(),
                                        menu.getMenuDescription(), menu.isMasterOnly(),
                                        grants.contains(menu.getMenuCode()) && !menu.isMasterOnly()))
                                .toList()))
                .toList();
        List<Integer> levels = IntStream.rangeClosed(2, 5)
                .filter(level -> me.scope().canManage(level))
                .boxed()
                .toList();
        return new AdminRoleListResponseVo(roles, groups, levels);
    }

    @Override
    @Transactional
    public Long createRole(Long adminUserId, AdminRoleSaveRequestVo request) {
        AdminAccess actor = lockAndRequire(adminUserId, AdminMenu.STAFF);
        requireLevel(actor, request.level());
        requireGrantable(actor, Set.of(), request.menuCodes());
        String name = request.roleName().strip();
        requireNewName(name);
        AdminRoleEntity role = roleRepository.save(
                AdminRoleEntity.create(name, request.level(), request.menuCodes()));
        adminAuditService.record(AuditAction.ROLE_CREATE, name, describe(request));
        return role.getAdminRoleId();
    }

    @Override
    @Transactional
    public void updateRole(Long adminUserId, Long roleId, AdminRoleSaveRequestVo request) {
        AdminAccess actor = lockAndRequire(adminUserId, AdminMenu.STAFF);
        AdminRoleEntity role = requireEditable(actor, roleId);
        requireLevel(actor, request.level());
        requireGrantable(actor, role.getMenuCodes(), request.menuCodes());
        String name = request.roleName().strip();
        if (!name.equals(role.getRoleName())) {
            requireNewName(name);
        }
        role.change(name, request.level(), request.menuCodes());
        adminAuditService.record(AuditAction.ROLE_UPDATE, name, describe(request));
    }

    @Override
    @Transactional
    public void deleteRole(Long adminUserId, Long roleId) {
        AdminAccess actor = lockAndRequire(adminUserId, AdminMenu.STAFF);
        AdminRoleEntity role = requireEditable(actor, roleId);
        if (roleMapper.countByRole(roleId) > 0) {
            throw new BusinessException(ErrorCode.ROLE_IN_USE);
        }
        roleRepository.delete(role);
        adminAuditService.record(AuditAction.ROLE_DELETE, role.getRoleName(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminMyMenuResponseVo myMenus(AdminAccess me) {
        Map<String, List<AdminMenuEntity>> menus = menusByGroup();
        List<AdminMyMenuResponseVo.Group> groups = groupRepository.findAllByOrderByDisplayOrder().stream()
                .map(group -> new AdminMyMenuResponseVo.Group(group.getMenuGroupName(),
                        menus.getOrDefault(group.getMenuGroupCode(), List.of()).stream()
                                .filter(menu -> me.canUse(menu.getMenuCode()))
                                .map(menu -> new AdminMyMenuResponseVo.Item(menu.getMenuCode(), menu.getMenuName()))
                                .toList()))
                .filter(group -> !group.menus().isEmpty())
                .toList();
        Map<AdminMenu, String> names = menus.values().stream().flatMap(List::stream)
                .collect(Collectors.toMap(AdminMenuEntity::getMenuCode, AdminMenuEntity::getMenuName));
        return new AdminMyMenuResponseVo(me.roleName(), me.master(), groups, names);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminMenuGroupResponseVo> listMenus() {
        Map<String, List<AdminMenuEntity>> menus = menusByGroup();
        return groupRepository.findAllByOrderByDisplayOrder().stream()
                .map(group -> new AdminMenuGroupResponseVo(group.getMenuGroupCode(), group.getMenuGroupName(),
                        menus.getOrDefault(group.getMenuGroupCode(), List.of()).stream()
                                .map(menu -> new AdminMenuGroupResponseVo.Item(menu.getMenuCode(), menu.getMenuName(),
                                        menu.isUsed(), menu.isHideable()))
                                .toList()))
                .toList();
    }

    @Override
    @Transactional
    public void renameGroup(Long adminUserId, String groupCode, String name) {
        requireMaster(adminUserId);
        AdminMenuGroupEntity group = groupRepository.findById(groupCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        String before = group.getMenuGroupName();
        group.rename(name.strip());
        adminAuditService.record(AuditAction.MENU_CHANGE, group.getMenuGroupName(), "묶음 이름: " + before);
    }

    @Override
    @Transactional
    public void updateMenu(Long adminUserId, AdminMenu menuCode, AdminMenuUpdateRequestVo request) {
        requireMaster(adminUserId);
        AdminMenuEntity menu = menuRepository.findById(menuCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (request.menuName() != null && !request.menuName().strip().equals(menu.getMenuName())) {
            String before = menu.getMenuName();
            menu.rename(request.menuName().strip());
            adminAuditService.record(AuditAction.MENU_CHANGE, menu.getMenuName(), "이름: " + before);
        }
        if (request.used() != null && request.used() != menu.isUsed()) {
            if (!menu.isHideable()) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "이 메뉴는 숨길 수 없어요");
            }
            menu.use(request.used());
            adminAuditService.record(AuditAction.MENU_CHANGE, menu.getMenuName(), request.used() ? "사용" : "숨김");
        }
    }

    @Override
    @Transactional
    public void reorderMenus(Long adminUserId, AdminMenuOrderRequestVo request) {
        requireMaster(adminUserId);
        Map<String, AdminMenuGroupEntity> groups = groupRepository.findAll().stream()
                .collect(Collectors.toMap(AdminMenuGroupEntity::getMenuGroupCode, Function.identity()));
        Map<String, List<AdminMenuEntity>> menus = menusByGroup();
        Set<String> seenGroups = new HashSet<>();
        for (AdminMenuOrderRequestVo.Group requested : request.groups()) {
            List<AdminMenuEntity> current = menus.getOrDefault(requested.groupCode(), List.of());
            Set<AdminMenu> codes = current.stream().map(AdminMenuEntity::getMenuCode).collect(Collectors.toSet());
            if (!groups.containsKey(requested.groupCode()) || !seenGroups.add(requested.groupCode())
                    || requested.menuCodes().size() != codes.size()
                    || !codes.equals(new HashSet<>(requested.menuCodes()))) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "메뉴 목록이 바뀌었어요. 다시 불러와 주세요");
            }
            groups.get(requested.groupCode()).moveTo(seenGroups.size());
            current.forEach(menu -> menu.moveTo(requested.menuCodes().indexOf(menu.getMenuCode()) + 1));
        }
        if (seenGroups.size() != groups.size()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "메뉴 목록이 바뀌었어요. 다시 불러와 주세요");
        }
        adminAuditService.record(AuditAction.MENU_CHANGE, "왼쪽 메뉴", "순서 변경");
    }

    private Map<String, List<AdminMenuEntity>> menusByGroup() {
        return menuRepository.findAllByOrderByDisplayOrder().stream()
                .collect(Collectors.groupingBy(AdminMenuEntity::getMenuGroupCode));
    }

    /** 내 권한에 준 메뉴. 숨긴 메뉴도 포함한다. */
    private Set<AdminMenu> grantsOf(AdminAccess me) {
        return me.master() ? EnumSet.allOf(AdminMenu.class)
                : roleRepository.findById(me.roleId()).map(AdminRoleEntity::getMenuCodes).orElseGet(Set::of);
    }

    private void requireMaster(Long adminUserId) {
        if (!lockAndRequire(adminUserId, AdminMenu.STAFF).master()) {
            throw new BusinessException(ErrorCode.MENU_FORBIDDEN);
        }
    }

    private AdminRoleEntity requireManageableRole(AdminAccess actor, Long roleId) {
        AdminRoleEntity role = roleRepository.findById(roleId)
                .filter(found -> actor.scope().canSee(found.getAdminRoleId(), found.getRoleLevel()))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (!actor.scope().canManage(role.getRoleLevel())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return role;
    }

    private AdminRoleEntity requireEditable(AdminAccess actor, Long roleId) {
        AdminRoleEntity role = requireManageableRole(actor, roleId);
        if (role.isMaster()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "마스터 권한은 고치거나 지울 수 없어요");
        }
        return role;
    }

    private static void requireLevel(AdminAccess actor, int level) {
        if (level < 2 || !actor.scope().canManage(level)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "내 권한보다 낮은 레벨만 정할 수 있어요");
        }
    }

    /** 더하거나 빼는 메뉴는 내가 가진 것이어야 한다. 마스터 전용 메뉴는 누구에게도 주지 않는다. */
    private void requireGrantable(AdminAccess actor, Set<AdminMenu> before, Set<AdminMenu> after) {
        boolean masterOnly = menuRepository.findAllById(after).stream().anyMatch(AdminMenuEntity::isMasterOnly);
        if (masterOnly) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "마스터 전용 메뉴는 줄 수 없어요");
        }
        Set<AdminMenu> changed = new HashSet<>(before);
        changed.addAll(after);
        changed.removeIf(menu -> before.contains(menu) && after.contains(menu));
        if (!grantsOf(actor).containsAll(changed)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "내가 쓸 수 없는 메뉴는 더하거나 뺄 수 없어요");
        }
    }

    private void requireNewName(String name) {
        if (roleRepository.existsByRoleName(name)) {
            throw new BusinessException(ErrorCode.ROLE_NAME_DUPLICATED);
        }
    }

    private static String describe(AdminRoleSaveRequestVo request) {
        return "레벨 " + request.level() + " · 메뉴 " + request.menuCodes().size() + "개";
    }
}

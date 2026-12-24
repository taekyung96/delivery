package com.delivery.user.service.impl;

import com.delivery.auth.service.AuthService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.order.service.OrderCustomerService;
import com.delivery.review.service.ReviewService;
import com.delivery.user.entity.SocialAccountEntity;
import com.delivery.user.entity.UserAddressEntity;
import com.delivery.user.entity.UserEntity;
import com.delivery.user.repository.SocialAccountRepository;
import com.delivery.user.repository.UserAddressRepository;
import com.delivery.user.repository.UserRepository;
import com.delivery.user.service.MyService;
import com.delivery.user.vo.MyInfoResponseVo;
import com.delivery.user.vo.UserAddressResponseVo;
import com.delivery.user.vo.UserAddressSaveRequestVo;
import com.delivery.user.vo.UserAddressSaveResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

import static com.delivery.global.util.TextUtils.blankToNull;

/**
 * 손님 내 정보·배송지 구현.
 */
@Service
@RequiredArgsConstructor
public class MyServiceImpl implements MyService {

    private static final int ADDRESS_MAX_COUNT = 10;

    private final UserRepository userRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final UserAddressRepository userAddressRepository;
    private final ReviewService reviewService;
    private final OrderCustomerService orderCustomerService;
    private final AuthService authService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public MyInfoResponseVo findMyInfo(Long userId) {
        return new MyInfoResponseVo(requireUser(userId).getUserName(),
                socialAccountRepository.findFirstByUserIdOrderBySocialAccountId(userId)
                        .map(SocialAccountEntity::getProvider).orElse(null),
                userAddressRepository.countByUserId(userId), reviewService.countMyReviews(userId));
    }

    @Override
    @Transactional
    public void changeName(Long userId, String userName) {
        lock(userId);
        requireUser(userId).changeName(userName);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserAddressResponseVo> findAddresses(Long userId) {
        return userAddressRepository.findByUserIdOrderByDefaultAddressDescUserAddressIdDesc(userId).stream()
                .map(UserAddressResponseVo::masked).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserAddressResponseVo findAddress(Long userId, Long userAddressId) {
        return UserAddressResponseVo.full(requireAddress(userId, userAddressId));
    }

    @Override
    @Transactional
    public UserAddressSaveResponseVo addAddress(Long userId, UserAddressSaveRequestVo request) {
        lock(userId);
        int count = userAddressRepository.countByUserId(userId);
        if (count >= ADDRESS_MAX_COUNT) {
            throw new BusinessException(ErrorCode.ADDRESS_LIMIT);
        }
        UserAddressEntity address = userAddressRepository.save(UserAddressEntity.create(userId,
                request.addressName().trim(), request.address().trim(), blankToNull(request.addressDetail()),
                request.receiverPhone()));
        if (count == 0 || request.defaultAddress()) {
            moveDefaultTo(address);
        }
        return new UserAddressSaveResponseVo(address.getUserAddressId());
    }

    @Override
    @Transactional
    public void changeAddress(Long userId, Long userAddressId, UserAddressSaveRequestVo request) {
        lock(userId);
        UserAddressEntity address = requireAddress(userId, userAddressId);
        address.change(request.addressName().trim(), request.address().trim(), blankToNull(request.addressDetail()),
                request.receiverPhone());
        if (request.defaultAddress()) {
            moveDefaultTo(address);
        }
    }

    @Override
    @Transactional
    public void changeDefaultAddress(Long userId, Long userAddressId) {
        lock(userId);
        moveDefaultTo(requireAddress(userId, userAddressId));
    }

    @Override
    @Transactional
    public void deleteAddress(Long userId, Long userAddressId) {
        lock(userId);
        UserAddressEntity address = requireAddress(userId, userAddressId);
        userAddressRepository.delete(address);
        // 기본은 회원당 1개(unique)라 지우기를 먼저 반영한다
        userAddressRepository.flush();
        if (address.isDefaultAddress()) {
            userAddressRepository.findFirstByUserIdOrderByUserAddressIdDesc(userId)
                    .ifPresent(UserAddressEntity::markDefault);
        }
    }

    @Override
    @Transactional
    public void withdraw(Long userId) {
        lock(userId);
        orderCustomerService.closeForWithdrawal(userId);
        userAddressRepository.deleteByUserId(userId);
        socialAccountRepository.deleteByUserId(userId);
        requireUser(userId).withdraw(OffsetDateTime.now(clock));
        authService.revokeAllTokens(userId);
    }

    /** 기본은 회원당 1개(unique)라 이전 기본 해제를 먼저 반영한다. */
    private void moveDefaultTo(UserAddressEntity address) {
        if (address.isDefaultAddress()) {
            return;
        }
        userAddressRepository.findByUserIdAndDefaultAddressTrue(address.getUserId())
                .ifPresent(UserAddressEntity::unmarkDefault);
        userAddressRepository.flush();
        address.markDefault();
    }

    private void lock(Long userId) {
        userRepository.lockByUserId(userId).orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
    }

    private UserEntity requireUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
    }

    private UserAddressEntity requireAddress(Long userId, Long userAddressId) {
        return userAddressRepository.findByUserAddressIdAndUserId(userAddressId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ADDRESS_NOT_FOUND));
    }
}

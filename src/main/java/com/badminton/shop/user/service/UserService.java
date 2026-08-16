package com.badminton.shop.user.service;

import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.user.dto.AddressRequest;
import com.badminton.shop.user.dto.AddressResponse;
import com.badminton.shop.user.dto.UpdateProfileRequest;
import com.badminton.shop.user.dto.UserProfileResponse;
import com.badminton.shop.user.entity.Address;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.AddressRepository;
import com.badminton.shop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    public UserProfileResponse getProfile(Long userId) {
        return UserProfileResponse.from(findUserOrThrow(userId));
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUserOrThrow(userId);
        user.setFullName(request.fullName());
        user.setPhone(blankToNull(request.phone()));
        return UserProfileResponse.from(user);
    }

    public List<AddressResponse> listAddresses(Long userId) {
        return addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId).stream()
                .map(AddressResponse::from)
                .toList();
    }

    @Transactional
    public AddressResponse createAddress(Long userId, AddressRequest request) {
        User user = findUserOrThrow(userId);

        List<Address> existing = addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId);
        // Địa chỉ đầu tiên buộc phải là mặc định, nếu không user sẽ có sổ địa chỉ mà
        // không địa chỉ nào được đánh dấu mặc định để checkout chọn sẵn.
        boolean makeDefault = request.isDefault() || existing.isEmpty();

        if (makeDefault) {
            clearExistingDefault(userId);
        }

        Address address = Address.builder()
                .user(user)
                .recipientName(request.recipientName())
                .phone(request.phone())
                .province(request.province())
                .district(request.district())
                .ward(request.ward())
                .street(request.street())
                .isDefault(makeDefault)
                .build();

        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse updateAddress(Long userId, Long addressId, AddressRequest request) {
        Address address = findAddressOrThrow(userId, addressId);

        if (request.isDefault() && !address.isDefault()) {
            clearExistingDefault(userId);
        }

        address.setRecipientName(request.recipientName());
        address.setPhone(request.phone());
        address.setProvince(request.province());
        address.setDistrict(request.district());
        address.setWard(request.ward());
        address.setStreet(request.street());
        address.setDefault(request.isDefault());

        return AddressResponse.from(address);
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = findAddressOrThrow(userId, addressId);
        boolean wasDefault = address.isDefault();

        addressRepository.delete(address);

        // Không để user rơi vào cảnh còn địa chỉ nhưng không cái nào là mặc định.
        if (wasDefault) {
            addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId).stream()
                    .filter(remaining -> !remaining.getId().equals(addressId))
                    .findFirst()
                    .ifPresent(remaining -> remaining.setDefault(true));
        }
    }

    private void clearExistingDefault(Long userId) {
        List<Address> addresses = addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId);
        addresses.forEach(a -> a.setDefault(false));
        addressRepository.saveAll(addresses);
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy người dùng"));
    }

    private Address findAddressOrThrow(Long userId, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy địa chỉ"));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}

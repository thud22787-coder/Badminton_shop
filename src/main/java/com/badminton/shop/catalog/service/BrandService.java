package com.badminton.shop.catalog.service;

import com.badminton.shop.catalog.dto.BrandResponse;
import com.badminton.shop.catalog.repository.BrandRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BrandService {

    private final BrandRepository brandRepository;

    public List<BrandResponse> listAll() {
        return brandRepository.findAllByOrderByNameAsc().stream()
                .map(BrandResponse::from)
                .toList();
    }
}

package com.nuclei.user.dao.impl;

import com.nuclei.user.dao.IAddressDao;
import com.nuclei.user.entity.AddressEntity;
import com.nuclei.user.entity.UserEntity;
import com.nuclei.user.repository.AddressRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

@Slf4j
@Repository
public class AddressDaoImpl implements IAddressDao {

    private final AddressRepository addressRepository;

    public AddressDaoImpl(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @Override
    public AddressEntity save(AddressEntity address) {
        log.debug("Saving address for user: {}", address.getUser().getUserId());
        return addressRepository.save(address);
    }

    @Override
    public List<AddressEntity> findByUserAndStatusTrue(UserEntity user) {
        log.debug("Finding active addresses for user: {}", user.getUserId());
        return addressRepository.findByUserAndStatusTrue(user);
    }

    @Override
    public void deleteById(Long id) {
        log.debug("Deleting address with id: {}", id);
        addressRepository.deleteById(id);
    }
}

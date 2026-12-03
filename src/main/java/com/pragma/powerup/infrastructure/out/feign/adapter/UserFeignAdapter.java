package com.pragma.powerup.infrastructure.out.feign.adapter;

import com.pragma.powerup.domain.exception.ClientNotFoundException;
import com.pragma.powerup.domain.exception.OwnerNotFoundException;
import com.pragma.powerup.domain.exception.UserServiceUnavailableException;
import com.pragma.powerup.domain.model.Role;
import com.pragma.powerup.domain.spi.IUserClientPort;
import com.pragma.powerup.infrastructure.out.feign.IUserFeignClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;

import static com.pragma.powerup.domain.util.ClientConstants.CLIENT_NOT_FOUND_MESSAGE;
import static com.pragma.powerup.domain.util.RestaurantConstants.OWNER_NOT_FOUND_MESSAGE;
import static com.pragma.powerup.domain.util.RestaurantConstants.USER_SERVICE_UNAVAILABLE_MESSAGE;

@RequiredArgsConstructor
public class UserFeignAdapter implements IUserClientPort {

    private final IUserFeignClient userFeignClient;

    @Override
    public Role getUserRole(Long userId) {
        try {
            return userFeignClient.getUserRole(userId).getRole();
        } catch (FeignException.NotFound e) {
            throw new OwnerNotFoundException(OWNER_NOT_FOUND_MESSAGE);
        } catch (FeignException e) {
            throw new UserServiceUnavailableException(USER_SERVICE_UNAVAILABLE_MESSAGE);
        }
    }

    @Override
    public String getUserPhone(Long userId) {
        try {
            return userFeignClient.getUserPhone(userId).getPhone();
        } catch (FeignException.NotFound e) {
            throw new ClientNotFoundException(CLIENT_NOT_FOUND_MESSAGE);
        } catch (FeignException e) {
            throw new UserServiceUnavailableException(USER_SERVICE_UNAVAILABLE_MESSAGE);
        }
    }
}

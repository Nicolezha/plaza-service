package com.pragma.powerup.infrastructure.configuration;

import com.pragma.powerup.domain.api.ICreateOrderServicePort;
import com.pragma.powerup.domain.api.IDishServicePort;
import com.pragma.powerup.domain.api.IOrderQueryServicePort;
import com.pragma.powerup.domain.api.IOrderStatusServicePort;
import com.pragma.powerup.domain.api.IRestaurantServicePort;
import com.pragma.powerup.domain.spi.*;
import com.pragma.powerup.domain.usecase.CreateOrderUseCase;
import com.pragma.powerup.domain.usecase.DishUseCase;
import com.pragma.powerup.domain.usecase.OrderQueryUseCase;
import com.pragma.powerup.domain.usecase.OrderStatusUseCase;
import com.pragma.powerup.domain.usecase.RestaurantUseCase;
import com.pragma.powerup.domain.validation.DishValidator;
import com.pragma.powerup.domain.validation.OrderValidator;
import com.pragma.powerup.domain.validation.PaginationValidator;
import com.pragma.powerup.domain.validation.RestaurantValidator;
import com.pragma.powerup.infrastructure.out.feign.*;
import com.pragma.powerup.infrastructure.out.feign.adapter.MessagingFeignAdapter;
import com.pragma.powerup.infrastructure.out.feign.adapter.TraceabilityFeignAdapter;
import com.pragma.powerup.infrastructure.out.feign.adapter.UserFeignAdapter;
import com.pragma.powerup.infrastructure.out.jpa.adapter.CategoryJpaAdapter;
import com.pragma.powerup.infrastructure.out.jpa.adapter.DishJpaAdapter;
import com.pragma.powerup.infrastructure.out.jpa.adapter.EmployeeRestaurantJpaAdapter;
import com.pragma.powerup.infrastructure.out.jpa.adapter.OrderJpaAdapter;
import com.pragma.powerup.infrastructure.out.jpa.adapter.RestaurantJpaAdapter;
import com.pragma.powerup.infrastructure.out.jpa.mapper.IDishEntityMapper;
import com.pragma.powerup.infrastructure.out.jpa.mapper.IEmployeeRestaurantEntityMapper;
import com.pragma.powerup.infrastructure.out.jpa.mapper.IOrderEntityMapper;
import com.pragma.powerup.infrastructure.out.jpa.mapper.IRestaurantEntityMapper;
import com.pragma.powerup.infrastructure.out.jpa.repository.ICategoryRepository;
import com.pragma.powerup.infrastructure.out.jpa.repository.IDishRepository;
import com.pragma.powerup.infrastructure.out.jpa.repository.IEmployeeRestaurantRepository;
import com.pragma.powerup.infrastructure.out.jpa.repository.IOrderRepository;
import com.pragma.powerup.infrastructure.out.jpa.repository.IRestaurantRepository;
import com.pragma.powerup.infrastructure.out.pin.RandomPinGeneratorAdapter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@RequiredArgsConstructor
public class BeanConfiguration {

    private final IRestaurantRepository restaurantRepository;
    private final IRestaurantEntityMapper restaurantEntityMapper;

    private final IUserFeignClient userFeignClient;

    private final IDishRepository dishRepository;
    private final IDishEntityMapper dishEntityMapper;
    private final ICategoryRepository categoryRepository;

    private final IOrderRepository orderRepository;
    private final IOrderEntityMapper orderEntityMapper;

    private final IEmployeeRestaurantRepository employeeRestaurantRepository;
    private final IEmployeeRestaurantEntityMapper employeeRestaurantEntityMapper;

    private final IMessagingFeignClient messagingFeignClient;
    private final ITraceabilityFeignClient traceabilityFeignClient;

    @Bean
    public IRestaurantPersistencePort restaurantPersistencePort() {
        return new RestaurantJpaAdapter(restaurantRepository, restaurantEntityMapper);
    }

    @Bean
    public IRestaurantServicePort restaurantServicePort() {
        return new RestaurantUseCase(restaurantPersistencePort(), restaurantValidator(),
                userClientPort(), paginationValidator(), employeeRestaurantPersistencePort());
    }

    @Bean
    public PaginationValidator paginationValidator(){
        return new PaginationValidator();
    }

    @Bean
    public RestaurantValidator restaurantValidator(){
        return new RestaurantValidator();
    }

    @Bean
    public IUserClientPort userClientPort(){
        return new UserFeignAdapter(userFeignClient);
    }

    @Bean
    public IDishServicePort dishServicePort() {
        return new DishUseCase(dishPersistencePort(), categoryPersistencePort(),
                dishValidator(), restaurantPersistencePort(), paginationValidator());
    }

    @Bean
    public IDishPersistencePort dishPersistencePort() {
        return new DishJpaAdapter(dishRepository, dishEntityMapper);
    }

    @Bean
    public ICategoryPersistencePort categoryPersistencePort() {
        return new CategoryJpaAdapter(categoryRepository);
    }

    @Bean
    public DishValidator dishValidator(){
        return new DishValidator();
    }

    @Bean
    public IOrderPersistencePort orderPersistencePort() {
        return new OrderJpaAdapter(orderRepository, orderEntityMapper);
    }

    @Bean
    public OrderValidator orderValidator() {
        return new OrderValidator();
    }

    @Bean
    public ICreateOrderServicePort createOrderServicePort() {
        return new CreateOrderUseCase(orderPersistencePort(), restaurantPersistencePort(),
                dishPersistencePort(), orderValidator(), traceabilityPort(), clock());
    }

    @Bean
    public IOrderQueryServicePort orderQueryServicePort() {
        return new OrderQueryUseCase(orderPersistencePort(), employeeRestaurantPersistencePort(),
                paginationValidator());
    }

    @Bean
    public IOrderStatusServicePort orderStatusServicePort() {
        return new OrderStatusUseCase(orderPersistencePort(), employeeRestaurantPersistencePort(),
                orderValidator(), pinGeneratorPort(), userClientPort(), notificationPort(),
                traceabilityPort());
    }

    @Bean
    public IPinGeneratorPort pinGeneratorPort() {
        return new RandomPinGeneratorAdapter();
    }

    @Bean
    public INotificationPort notificationPort() {
        return new MessagingFeignAdapter(messagingFeignClient);
    }

    @Bean
    public IEmployeeRestaurantPersistencePort employeeRestaurantPersistencePort() {
        return new EmployeeRestaurantJpaAdapter(employeeRestaurantRepository, employeeRestaurantEntityMapper);
    }

    @Bean
    public ITraceabilityPort traceabilityPort() {
        return new TraceabilityFeignAdapter(traceabilityFeignClient);
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

}
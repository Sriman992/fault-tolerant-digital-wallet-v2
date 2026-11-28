
package com.wallet.auth.repository;

import com.wallet.auth.entity.User;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class UserRepositoryIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void saveAndRetrieveUserSuccessfully() {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        User savedUser = userRepository.save(user);

        assertNotNull(savedUser.getId());

        User retrievedUser = userRepository
                .findById(savedUser.getId())
                .orElseThrow();

        assertEquals("drac", retrievedUser.getUsername());
        assertEquals("drac@gmail.com", retrievedUser.getEmail());
        assertEquals("USER", retrievedUser.getRole());
    }

    @Test
    void findUserByUsernameSuccessfully() {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        userRepository.save(user);

        var result = userRepository.findByUsername("drac");

        assertTrue(result.isPresent());
        assertEquals("drac", result.get().getUsername());
    }

    @Test
    void findUserByEmailSuccessfully() {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        userRepository.save(user);

        var result = userRepository.findByEmail("drac@gmail.com");

        assertTrue(result.isPresent());
        assertEquals("drac@gmail.com", result.get().getEmail());
    }

    @Test
    void checkUserExistenceSuccessfully() {

        User user = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        userRepository.save(user);

        assertTrue(userRepository.existsByUsername("drac"));
        assertTrue(userRepository.existsByEmail("drac@gmail.com"));

        assertFalse(userRepository.existsByUsername("unknown"));
        assertFalse(userRepository.existsByEmail("unknown@gmail.com"));
    }

    @Test
    void rejectDuplicateUsername() {

        User firstUser = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        User duplicateUser = new User(
                "drac",
                "another@gmail.com",
                "encodedPassword",
                "USER"
        );

        userRepository.saveAndFlush(firstUser);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(duplicateUser)
        );
    }

    @Test
    void rejectDuplicateEmail() {

        User firstUser = new User(
                "drac",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        User duplicateUser = new User(
                "another",
                "drac@gmail.com",
                "encodedPassword",
                "USER"
        );

        userRepository.saveAndFlush(firstUser);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(duplicateUser)
        );
    }
}

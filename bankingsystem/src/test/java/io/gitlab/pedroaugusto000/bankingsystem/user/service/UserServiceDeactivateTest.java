package io.gitlab.pedroaugusto000.bankingsystem.user.service;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.Account;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountType;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.ActiveAccountWithBalanceException;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.Mockito.*;

@DisplayName("UserService.deactivateUser")
public class UserServiceDeactivateTest extends UserServiceTestBase {

    /*
    private User user;
    private UUID userId;

    // ---------- Helpers ----------

    private void givenUserExists() {
        user = newUser();
        userId = user.getId();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    }

    private void givenActiveAccounts(List<Account> accounts) {
        when(accountRepository.findByUserIdAndStatus(userId, AccountStatus.ACTIVE))
                .thenReturn(accounts);
    }

    private Account newAccount(String number, AccountType type, String balance) {
        Account account = new Account(user, number, type);
        ReflectionTestUtils.setField(account, "balance", new BigDecimal(balance));
        return account;
    }

    private ThrowableAssert.ThrowingCallable deactivateUser() {
        return () -> userService.deactivateUser(userId);
    }

    // ---------- Happy path ----------

    @Nested
    @DisplayName("when request is valid")
    class WhenRequestIsValid {

        @BeforeEach
        void setUp() {
            givenUserExists();
        }

        private void assertUserWasDeactivated() {
            assertAll(
                    () -> assertThat(user.getStatus()).isEqualTo(Status.INACTIVE),
                    () -> assertThat(user.getTokenVersion()).isEqualTo(1)
            );
            verify(accountRepository, times(1))
                    .findByUserIdAndStatus(userId, AccountStatus.ACTIVE);
        }

        @Test
        @DisplayName("Should deactivate the user when there are no active accounts")
        void shouldDeactivateUserWhenThereAreNoActiveAccounts() {
            givenActiveAccounts(List.of());

            userService.deactivateUser(userId);

            assertUserWasDeactivated();
        }

        @Test
        @DisplayName("Should deactivate the user when the only active account has zero balance")
        void shouldDeactivateUserWhenActiveAccountHasZeroBalance() {
            givenActiveAccounts(List.of(newAccount("123456789", AccountType.CHECKING, "0")));

            userService.deactivateUser(userId);

            assertUserWasDeactivated();
        }

        @Test
        @DisplayName("Should deactivate the user when all active accounts have zero balance")
        void shouldDeactivateUserWhenAllActiveAccountsHaveZeroBalance() {
            givenActiveAccounts(
                    List.of(
                            newAccount("123456789", AccountType.CHECKING, "0"),
                            newAccount("987654321", AccountType.SAVING, "0")
            ));

            userService.deactivateUser(userId);

            assertUserWasDeactivated();
        }

        @Test
        @DisplayName("Should treat balances with different scales as zero (0 and 0.00)")
        void shouldTreatBalancesWithDifferentScalesAsZero() {
            givenActiveAccounts(
                    List.of(
                            newAccount("123456789", AccountType.CHECKING, "0"),
                            newAccount("987654321", AccountType.SAVING, "0")
                    ));

            userService.deactivateUser(userId);

            assertUserWasDeactivated();
        }
    }

    // ---------- Unhappy path ----------

    @Nested
    @DisplayName("when request is invalid")
    class WhenRequestIsInvalid {

        @Test
        @DisplayName("Should throw ResourceNotFoundException when the user does not exist")
        void shouldThrowResourceNotFoundExceptionWhenUserDoesNotExist() {
            user = newUser();
            userId = user.getId();
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(deactivateUser())
                    .isExactlyInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("User Not Found.");

            verifyNoInteractions(accountRepository);
        }

        @Nested
        @DisplayName("when user has accounts with non-zero balance")
        class WhenUserHasNonZeroBalance {

            @BeforeEach
            void setUp() {
                givenUserExists();
            }

            private void assertUserWasNotDeactivated() {
                assertAll(
                        () -> assertThat(user.getStatus()).isNotEqualTo(Status.INACTIVE),
                        () -> assertThat(user.getTokenVersion()).isZero()
                );
            }

            @Test
            @DisplayName("Should throw ActiveAccountWithBalanceException when an active account has positive balance")
            void shouldThrowActiveAccountWithBalanceExceptionWhenBalanceIsPositive() {
                givenActiveAccounts(List.of(newAccount("123456789", AccountType.CHECKING, "10.00")));

                assertThatThrownBy(deactivateUser())
                        .isExactlyInstanceOf(ActiveAccountWithBalanceException.class);

                assertUserWasNotDeactivated();
            }

            @Test
            @DisplayName("Should throw ActiveAccountWithBalanceException when an active account has negative balance")
            void shouldThrowActiveAccountWithBalanceExceptionWhenBalanceIsNegative() {
                givenActiveAccounts(List.of(newAccount("123456789", AccountType.CHECKING, "-10.00")));

                assertThatThrownBy(deactivateUser())
                        .isExactlyInstanceOf(ActiveAccountWithBalanceException.class);

                assertUserWasNotDeactivated();
            }

            @Test
            @DisplayName("Should throw ActiveAccountWithBalanceException when only one of several active accounts has non-zero balance")
            void shouldThrowActiveAccountWithBalanceExceptionWhenOnlyOneAccountHasNonZeroBalance() {
                givenActiveAccounts(
                        List.of(
                                newAccount("123456789", AccountType.CHECKING, "0"),
                                newAccount("987654321", AccountType.SAVING, "10.00")
                        ));

                assertThatThrownBy(deactivateUser())
                        .isExactlyInstanceOf(ActiveAccountWithBalanceException.class);

                assertUserWasNotDeactivated();
            }
        }
    }
     */
}

package com.fixlocal.service;

import com.fixlocal.dto.DisputeRequest;
import com.fixlocal.exception.UnauthorizedException;
import com.fixlocal.model.Booking;
import com.fixlocal.model.Dispute;
import com.fixlocal.model.Role;
import com.fixlocal.model.User;
import com.fixlocal.repository.BookingRepository;
import com.fixlocal.repository.DisputeRepository;
import com.fixlocal.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DisputeServiceSecurityTest {
    @Mock DisputeRepository disputeRepository;
    @Mock BookingRepository bookingRepository;
    @Mock UserRepository userRepository;
    @InjectMocks DisputeService disputeService;

    @Test
    void createDisputeUsesAuthenticatedReporterInsteadOfClientReporterId() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("customer@example.com");
        User customer = User.builder().id("customer-1").email("customer@example.com").role(Role.USER).build();
        Booking booking = Booking.builder().id("booking-1").userId("customer-1").tradespersonId("tradesperson-1").build();
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(customer));
        when(bookingRepository.findById("booking-1")).thenReturn(Optional.of(booking));
        when(disputeRepository.save(any(Dispute.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DisputeRequest request = new DisputeRequest();
        request.setBookingId("booking-1");
        request.setReporterId("forged-admin-id");
        request.setReason("Work not completed");

        Dispute created = disputeService.createDispute(request, authentication);
        assertThat(created.getReporterId()).isEqualTo("customer-1");
    }

    @Test
    void createDisputeRejectsNonParticipant() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("outsider@example.com");
        User outsider = User.builder().id("outsider").email("outsider@example.com").role(Role.USER).build();
        Booking booking = Booking.builder().id("booking-1").userId("customer-1").tradespersonId("tradesperson-1").build();
        when(userRepository.findByEmail("outsider@example.com")).thenReturn(Optional.of(outsider));
        when(bookingRepository.findById("booking-1")).thenReturn(Optional.of(booking));

        DisputeRequest request = new DisputeRequest();
        request.setBookingId("booking-1");
        request.setReason("Not my booking");

        assertThatThrownBy(() -> disputeService.createDispute(request, authentication))
                .isInstanceOf(UnauthorizedException.class);
        verify(disputeRepository, never()).save(any());
    }
}

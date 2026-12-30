package com.rentwheels.user.service;

import com.rentwheels.user.dto.UserDtos.VerifyDocumentRequest;
import com.rentwheels.user.entity.CustomerProfile;
import com.rentwheels.user.entity.UserDocument;
import com.rentwheels.user.repository.CustomerProfileRepository;
import com.rentwheels.user.repository.StaffProfileRepository;
import com.rentwheels.user.repository.UserDocumentRepository;
import com.rentwheels.user.security.SecurityConfig.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserProfileServiceTest {

    @Test
    void verifyDrivingLicenceUpdatesCustomerProfile() {
        CustomerProfileRepository custRepo = mock(CustomerProfileRepository.class);
        StaffProfileRepository staffRepo = mock(StaffProfileRepository.class);
        UserDocumentRepository docRepo = mock(UserDocumentRepository.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);

        UserDocument doc = new UserDocument();
        doc.setUserId(10L);
        doc.setDocumentType("DRIVING_LICENCE_FRONT");
        doc.setFileName("dl.png");
        doc.setFilePath("uuid.png");

        CustomerProfile profile = new CustomerProfile();
        profile.setUserId(10L);
        profile.setFullName("Test");
        profile.setEmail("t@example.com");

        when(docRepo.findById(5L)).thenReturn(Optional.of(doc));
        when(docRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(custRepo.findByUserId(10L)).thenReturn(Optional.of(profile));

        var svc = new UserProfileService(custRepo, staffRepo, docRepo, kafka, "./target/test-uploads");
        var res = svc.verifyDocument(5L, new VerifyDocumentRequest("VERIFIED", null),
                new UserPrincipal(1L, "admin@rentwheels.com", "ADMIN", "Admin"));

        assertThat(res.verificationStatus()).isEqualTo("VERIFIED");
        assertThat(profile.getVerificationStatus()).isEqualTo("VERIFIED");
        verify(custRepo).save(profile);
    }
}

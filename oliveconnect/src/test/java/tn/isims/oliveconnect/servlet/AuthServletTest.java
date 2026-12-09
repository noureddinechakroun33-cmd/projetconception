package tn.isims.oliveconnect.servlet;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.model.DemandeInscription;
import tn.isims.oliveconnect.model.Notification;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Utilisateur;
import tn.isims.oliveconnect.service.SignupNotificationService;
import tn.isims.oliveconnect.xml.XmlService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServletTest {

    @Test
    void pendingSignupRequestsNotifyAdminsOnlyOnceAndResolvedRequestNotificationsCanBeRemoved() {
        OliveConnectData data = XmlService.unmarshal(
                XmlService.readResourceAsString("/samples/seed-oliveconnect.xml"), OliveConnectData.class);
        Utilisateur secondAdmin = new Utilisateur("TESTADMIN", "Test", "Admin",
                "test-admin@example.test", "password", "ADMIN");
        data.getUtilisateurs().add(secondAdmin);
        data.getDemandesInscription().add(new DemandeInscription(
                "DTEST", "Test Visitor", "visitor@example.test", "2026-12-09", "En attente"));
        data.getDemandesInscription().add(new DemandeInscription(
                "DOTHER", "Another Visitor", "another@example.test", "2026-12-09", "En attente"));
        data.getDemandesInscription().add(new DemandeInscription(
                "DREJECTED", "Rejected Visitor", "rejected@example.test", "2026-12-09", "Refusée"));

        assertTrue(SignupNotificationService.ensurePendingSignupNotifications(data));

        List<Notification> adminNotifications = data.getNotifications().stream()
                .filter(notification -> notification.getMessage().contains("[DTEST]"))
                .toList();
        assertEquals(2, adminNotifications.size());
        assertTrue(adminNotifications.stream().allMatch(notification -> !notification.isLue()));
        assertTrue(adminNotifications.stream().allMatch(notification ->
                "ADMIN".equals(notification.getDestinataireRef().getRole())));
        assertFalse(SignupNotificationService.ensurePendingSignupNotifications(data));
        assertEquals(2, data.getNotifications().stream()
                .filter(notification -> notification.getMessage().contains("[DTEST]"))
                .count());

        SignupNotificationService.removeNotificationsForRequest(data, "DTEST");
        assertEquals(0, data.getNotifications().stream()
                .filter(notification -> notification.getMessage().contains("[DTEST]"))
                .count());
        assertEquals(2, data.getNotifications().stream()
                .filter(notification -> notification.getMessage().contains("[DOTHER]"))
                .count());
        assertTrue(XmlService.validate(XmlService.marshal(data), "/xsd/oliveconnect.xsd").isValid());
    }
}

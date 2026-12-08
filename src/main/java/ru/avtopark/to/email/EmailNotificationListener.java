package ru.avtopark.to.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.avtopark.to.notification.Notification;
import ru.avtopark.to.notification.NotificationCreatedEvent;
import ru.avtopark.to.notification.NotificationService;
import ru.avtopark.to.notification.NotificationType;
import ru.avtopark.to.user.AppUser;
import ru.avtopark.to.user.AppUserRepository;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Отправка email после фиксации транзакции (чтобы не слать письмо об откатившемся изменении)
 * и асинхронно (чтобы медленный SMTP не тормозил API).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationListener {

    private final EmailProperties properties;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final NotificationService notificationService;
    private final AppUserRepository userRepository;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNotificationCreated(NotificationCreatedEvent event) {
        if (!properties.isEnabled()) {
            return;
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("Email-уведомления включены, но не настроен spring.mail.host — письмо не отправлено");
            return;
        }
        Optional<Notification> found = notificationService.findWithVehicle(event.notificationId());
        if (found.isEmpty()) {
            return;
        }
        Notification n = found.get();
        Set<String> to = recipients();
        if (to.isEmpty()) {
            log.debug("Нет получателей email для уведомления id={}", n.getId());
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.getFrom());
        message.setTo(to.toArray(String[]::new));
        message.setSubject(properties.getSubjectPrefix() + " "
                + (n.getType() == NotificationType.OVERDUE ? "Срок ТО наступил" : "Приближается ТО")
                + ": " + n.getVehicle().getPlateNumber());
        message.setText("""
                Здравствуйте!

                %s

                Техника: %s %s, госномер %s
                Текущий пробег: %d км

                Откройте раздел «Техническое обслуживание» в приложении «Автопарк-ТО», чтобы запланировать работы.

                Это автоматическое письмо, отвечать на него не нужно.
                """.formatted(n.getMessage(), n.getVehicle().getBrand(), n.getVehicle().getModel(),
                n.getVehicle().getPlateNumber(), n.getVehicle().getCurrentMileage()));
        try {
            sender.send(message);
            notificationService.markEmailSent(n.getId());
            log.info("Email по уведомлению id={} отправлен: {}", n.getId(), to);
        } catch (MailException ex) {
            log.error("Не удалось отправить email по уведомлению id={}: {}", n.getId(), ex.getMessage());
        }
    }

    private Set<String> recipients() {
        Set<String> to = new LinkedHashSet<>();
        properties.getRecipients().stream().filter(s -> s != null && !s.isBlank()).map(String::trim).forEach(to::add);
        if (properties.isSendToUsers()) {
            userRepository.findByEnabledTrueAndEmailIsNotNull().stream().map(AppUser::getEmail).forEach(to::add);
        }
        return to;
    }
}

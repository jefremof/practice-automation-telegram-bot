package ru.itmo.infra.handler.usecase.start;

import lombok.NoArgsConstructor;
import lombok.SneakyThrows;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import ru.itmo.application.AuthorizationService;
import ru.itmo.application.ContextHolder;
import ru.itmo.application.EduStreamService;
import ru.itmo.application.StudentService;
import ru.itmo.bot.CallbackData;
import ru.itmo.bot.MessageDTO;
import ru.itmo.bot.MessageToUser;
import ru.itmo.domain.model.Student;
import ru.itmo.domain.type.StudentStatus;
import ru.itmo.exception.BadRequestException;
import ru.itmo.exception.InternalException;
import ru.itmo.infra.handler.Handler;
import ru.itmo.infra.handler.usecase.admin.companyapproval.ListCompanyApprovalRequestsCommand;
import ru.itmo.infra.handler.usecase.admin.gotostream.GotoStreamCommand;
import ru.itmo.infra.handler.usecase.admin.initedustream.InitEduStreamCommand;
import ru.itmo.infra.handler.usecase.user.UserCommand;
import ru.itmo.infra.handler.usecase.user.guide.GuideMenuCommand;
import ru.itmo.infra.handler.usecase.user.manual.ManualEditStartCommand;
import ru.itmo.infra.handler.usecase.user.studentregistration.StudentRegistrationStartCommand;
import ru.itmo.infra.handler.usecase.user.studentstatus.StatusCommand;
import ru.itmo.infra.storage.GuideRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@NoArgsConstructor
public class StartCommand implements UserCommand {
    @Override
    @SneakyThrows
    public MessageToUser execute(MessageDTO message) {
        ContextHolder.endCommand(message.getChatId());
        Handler.updateCommandsDropOut(message.getChatId());

        if (AuthorizationService.isBanned(message.getChatId())) {
            return bannedStartCommand(message);
        }

        if (AuthorizationService.canDoAdminActions(message.getChatId())) {
            return adminStartCommand(message);
        }

        return userStartCommand(message);
    }

    private MessageToUser bannedStartCommand(MessageDTO message) {
        return MessageToUser.builder()
                .text("Рљ СЃРѕР¶Р°Р»РµРЅРёСЋ, РІС‹ Р±С‹Р»Рё Р·Р°Р±Р°РЅРµРЅС‹ Р°РґРјРёРЅРёСЃС‚СЂР°С‚РѕСЂРѕРј. Р”РѕСЃС‚СѓРї РєРѕ РІСЃРµРј РєРѕРјР°РЅРґР°Рј Р·Р°РїСЂРµС‰РµРЅ. Р”Р»СЏ СЂР°Р·Р±Р°РЅР° С‚СЂРµР±СѓРµС‚СЃСЏ СЃРІСЏР·Р°С‚СЊСЃСЏ СЃ РїСЂРµРїРѕРґР°РІР°С‚РµР»РµРј Рё РІС‹СЏСЃРЅРёС‚СЊ РїСЂРёС‡РёРЅСѓ Р±Р°РЅР°")
                .needRewriting(true)
                .build();
    }

    private MessageToUser adminStartCommand(MessageDTO message) throws InternalException {
        var streams = EduStreamService.findAllEduStreams();

        var streamNames = new ArrayList<String>(streams.size());
        for (var stream : streams) {
            streamNames.add(stream.getName());
        }

        return MessageToUser.builder()
                .text("РђРґРјРёРЅ РїР°РЅРµР»СЊ\n\nРћС‚СЃСЋРґР° РІС‹ РјРѕР¶РµС‚Рµ СѓРїСЂР°РІР»СЏС‚СЊ РїРѕС‚РѕРєР°РјРё СЃС‚СѓРґРµРЅС‚РѕРІ Рё РѕС‚СЃР»РµР¶РёРІР°С‚СЊ РёС… СЃС‚Р°С‚СѓСЃ!\n\nР’С‹Р±РµСЂРёС‚Рµ РїРѕС‚РѕРє СЃ РєРѕС‚РѕСЂС‹Рј С…РѕС‚РёС‚Рµ СЂР°Р±РѕС‚Р°С‚СЊ РёР»Рё РІРІРµРґРёС‚Рµ РєРѕРјР°РЅРґСѓ (`/help` РґР»СЏ РїРѕРјРѕС‰Рё)")
                .keyboardMarkup(getAdminKeyboard(streamNames))
                .needRewriting(true)
                .build();
    }

    private MessageToUser userStartCommand(MessageDTO message) {
        StudentStatus status = null;
        try {
            Optional<String> activeEduStreamOpt = StudentService.findActiveEduStreamNameByChatId(message.getChatId());

            if (activeEduStreamOpt.isPresent()) {
                Optional<Student> studentOpt = StudentService.findStudentByChatIdAndEduStreamName(
                        message.getChatId(),
                        activeEduStreamOpt.get()
                );
                if (studentOpt.isPresent()) {
                    status = studentOpt.get().getStatus();
                }
            }
        } catch (InternalException | BadRequestException e) {
        }

        return MessageToUser.builder()
                .text("Р“Р»Р°РІРЅРѕРµ РјРµРЅСЋ СЃС‚СѓРґРµРЅС‚Р°\n\nР—РґРµСЃСЊ РІС‹ РјРѕР¶РµС‚Рµ СѓРїСЂР°РІР»СЏС‚СЊ СЃРІРѕРµР№ РїСЂР°РєС‚РёРєРѕР№")
                .keyboardMarkup(getUserKeyboard(status))
                .needRewriting(true)
                .build();
    }

    @Override
    public boolean isNextCallNeeded() {
        return false;
    }

    @Override
    public String getName() {
        return "/start";
    }

    @Override
    public String getDescription() {
        return "Р“Р»Р°РІРЅРѕРµ РјРµРЅСЋ";
    }

    private static ReplyKeyboard getAdminKeyboard(List<String> streamNames) {
        var markupBuilder = InlineKeyboardMarkup.builder();
        for (var streamName : streamNames) {
            var callbackData = CallbackData.builder()
                    .command(new GotoStreamCommand().getName())
                    .key("eduStreamName")
                    .value(streamName)
                    .build();
            var keyboardRow = new InlineKeyboardRow(
                    InlineKeyboardButton.builder()
                            .text(streamName)
                            .callbackData(callbackData.toString())
                            .build()
            );
            markupBuilder.keyboardRow(keyboardRow);
        }

        var initStreamCallbackData = CallbackData.builder()
                .command(new InitEduStreamCommand().getName())
                .build();
        markupBuilder.keyboardRow(new InlineKeyboardRow(
                InlineKeyboardButton.builder()
                        .text(registerIcon + " Р”РѕР±Р°РІРёС‚СЊ РЅРѕРІС‹Р№ РїРѕС‚РѕРє")
                        .callbackData(initStreamCallbackData.toString())
                        .build()
        ));

        markupBuilder.keyboardRow(new InlineKeyboardRow(
                InlineKeyboardButton.builder()
                        .text("рџ“– РћС‚РєСЂС‹С‚СЊ РјР°РЅСѓР°Р»")
                        .callbackData(CallbackData.builder()
                                .command(GuideMenuCommand.COMMAND_NAME)
                                .build()
                                .toString())
                        .build()
        ));

        markupBuilder.keyboardRow(new InlineKeyboardRow(
                InlineKeyboardButton.builder()
                        .text("вњЏпёЏ Р РµРґР°РєС‚РёСЂРѕРІР°С‚СЊ РјР°РЅСѓР°Р»")
                        .callbackData(CallbackData.builder()
                                .command(ManualEditStartCommand.COMMAND_NAME)
                                .build()
                                .toString())
                        .build()
        ));

        var helpCallbackData = CallbackData.builder()
                .command("/help")
                .build();
        markupBuilder.keyboardRow(new InlineKeyboardRow(
                InlineKeyboardButton.builder()
                        .text(helpIcon + " РЎРїСЂР°РІРєР° СЃ РєРѕРјР°РЅРґР°РјРё")
                        .callbackData(helpCallbackData.toString())
                        .build()
        ));

        var requestsCallbackData = CallbackData.builder()
                .command(new ListCompanyApprovalRequestsCommand().getName())
                .build();
        markupBuilder.keyboardRow(new InlineKeyboardRow(
                InlineKeyboardButton.builder()
                        .text("Р—Р°СЏРІРєРё РЅР° РєРѕРјРїР°РЅРёРё")
                        .callbackData(requestsCallbackData.toString())
                        .build()
        ));

        return markupBuilder.build();
    }

    private static ReplyKeyboard getMarkupKeyboardForStart() {
        var markupBuilder = InlineKeyboardMarkup.builder()
                .keyboardRow(
                        new InlineKeyboardRow(
                                InlineKeyboardButton.builder()
                                        .text(registerIcon + " Р РµРіРёСЃС‚СЂР°С†РёСЏ")
                                        .callbackData(
                                                CallbackData.builder()
                                                        .command(new StudentRegistrationStartCommand().getName())
                                                        .build()
                                                        .toString()
                                        ).build()
                        ));
        appendGuideSectionRows(markupBuilder);
        return markupBuilder.build();
    }

    private static ReplyKeyboard getUserKeyboard(StudentStatus status) {
        if (status == null) {
            return getMarkupKeyboardForStart();
        }

        var markupBuilder = InlineKeyboardMarkup.builder();

        // Р”РѕР±Р°РІРёРј РєРЅРѕРїРєСѓ "РњРѕР№ СЃС‚Р°С‚СѓСЃ" РІ Р»СЋР±РѕРј СЃР»СѓС‡Р°Рµ
        markupBuilder.keyboardRow(new InlineKeyboardRow(
                InlineKeyboardButton.builder()
                        .text("РњРѕР№ СЃС‚Р°С‚СѓСЃ")
                        .callbackData(CallbackData.builder()
                                .command(new StatusCommand().getName())
                                .build()
                                .toString())
                        .build()
        ));

        appendGuideSectionRows(markupBuilder);

        // Р”РѕР±Р°РІР»СЏРµРј РѕСЃС‚Р°Р»СЊРЅС‹Рµ РєРѕРјР°РЅРґС‹
        Handler.getAvailableStudentCommands(status).forEach(cmd -> {
            if (cmd instanceof UserCommand userCmd && !cmd.getName().equals(new StatusCommand().getName())) {
                markupBuilder.keyboardRow(new InlineKeyboardRow(
                        InlineKeyboardButton.builder()
                                .text(userCmd.getDisplayName())
                                .callbackData(
                                        CallbackData.builder()
                                                .command(userCmd.getName())
                                                .build()
                                                .toString())
                                .build()
                ));
            }
        });

        return markupBuilder.build();
    }

    private static void appendGuideSectionRows(InlineKeyboardMarkup.InlineKeyboardMarkupBuilder markupBuilder) {
        try {
            for (var section : GuideRepository.findAllActiveSectionsOrdered()) {
                markupBuilder.keyboardRow(new InlineKeyboardRow(
                        InlineKeyboardButton.builder()
                                .text(trimForTelegramButton(section.getTitle()))
                                .callbackData(CallbackData.builder()
                                        .command(section.getCommand())
                                        .build()
                                        .toString())
                                .build()
                ));
            }
        } catch (InternalException ignored) {
        }
    }

    private static String trimForTelegramButton(String text) {
        if (text == null) {
            return "";
        }
        if (text.length() <= 64) {
            return text;
        }
        return text.substring(0, 61) + "...";
    }
}

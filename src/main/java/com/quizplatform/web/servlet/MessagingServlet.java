package com.quizplatform.web.servlet;

import com.quizplatform.model.Message;
import com.quizplatform.model.User;
import com.quizplatform.web.util.ServiceRegistry;
import com.quizplatform.web.util.WebAppUtils;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * Platform messaging controller for communication between Participants,
 * Quiz Creators, and Administrators.
 */
@WebServlet(name = "MessagingServlet", urlPatterns = {"/messages"})
public class MessagingServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = WebAppUtils.getAuthenticatedUser(req);
        var messageService = ServiceRegistry.messageService();
        boolean enabled = messageService.isMessagingEnabled();
        req.setAttribute("messagingDisabled", !enabled);

        if (enabled) {
            List<User> contacts = messageService.getAvailableContacts(currentUser);
            int partnerId = WebAppUtils.parsePositiveInt(req.getParameter("partnerId"), 0);
            if (partnerId == 0 && !contacts.isEmpty()) {
                partnerId = contacts.get(0).getId();
            }

            User partner = findEligibleContact(contacts, partnerId);
            if (partner != null) {
                messageService.markConversationAsRead(currentUser.getId(), partner.getId());
                List<Message> conversation = messageService.getConversation(currentUser.getId(), partner.getId());
                req.setAttribute("partner", partner);
                req.setAttribute("conversation", conversation);
            }
            req.setAttribute("contacts", contacts);
        }

        WebAppUtils.forward(req, resp, "/WEB-INF/views/common/messages.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = WebAppUtils.getAuthenticatedUser(req);
        int receiverId = WebAppUtils.parsePositiveInt(req.getParameter("receiverId"), 0);
        String text = req.getParameter("messageText");

        try {
            if (receiverId <= 0 || receiverId == currentUser.getId()) {
                throw new IllegalArgumentException("Please select a valid recipient.");
            }
            List<User> contacts = ServiceRegistry.messageService().getAvailableContacts(currentUser);
            if (findEligibleContact(contacts, receiverId) == null) {
                throw new SecurityException("Access Denied: You cannot message this user.");
            }
            ServiceRegistry.messageService().sendMessage(currentUser.getId(), receiverId, text);
            WebAppUtils.setFlashSuccess(req, "Message sent.");
        } catch (Exception ex) {
            WebAppUtils.setFlashError(req, WebAppUtils.toSafeErrorMessage(ex));
        }

        resp.sendRedirect(req.getContextPath() + "/messages" + (receiverId > 0 ? ("?partnerId=" + receiverId) : ""));
    }

    private User findEligibleContact(List<User> contacts, int userId) {
        if (userId <= 0 || contacts == null) return null;
        for (User u : contacts) {
            if (u.getId() == userId) {
                return u;
            }
        }
        return null;
    }
}

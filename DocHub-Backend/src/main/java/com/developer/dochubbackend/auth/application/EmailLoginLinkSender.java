package com.developer.dochubbackend.auth.application;

public interface EmailLoginLinkSender {
    boolean sendLoginLink(String email, String loginLink);
}

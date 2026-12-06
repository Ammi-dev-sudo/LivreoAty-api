package com.example.tpe.livraison.controller.web;

import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.exception.ResourceNotFoundException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice(basePackages = "com.example.tpe.livraison.controller.web")
public class WebExceptionHandler {

    @ExceptionHandler({ BusinessException.class, ResourceNotFoundException.class })
    public String handle(RuntimeException exception, Model model) {
        model.addAttribute("error", exception.getMessage());
        return "livraison/error";
    }
}

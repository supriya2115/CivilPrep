package com.civilprep.civilprep.security;

import com.civilprep.civilprep.dto.StudentLoginRequest;
import com.civilprep.civilprep.dto.StudentLoginResponse;
import com.civilprep.civilprep.exception.InvalidCredentialsException;
import com.civilprep.civilprep.service.StudentService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

public class StudentAuthenticationProvider implements AuthenticationProvider {

    private final StudentService studentService;

    public StudentAuthenticationProvider(StudentService studentService) {
        this.studentService = studentService;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        StudentLoginRequest request = new StudentLoginRequest();
        request.setEmail(authentication.getName());
        request.setPassword(authentication.getCredentials().toString());

        try {
            StudentLoginResponse student = studentService.loginStudent(request);
            return new UsernamePasswordAuthenticationToken(
                    new StudentPrincipal(student.getId(), student.getFullName(), student.getEmail()),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
            );
        } catch (InvalidCredentialsException exception) {
            throw new BadCredentialsException("Invalid email or password.", exception);
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}

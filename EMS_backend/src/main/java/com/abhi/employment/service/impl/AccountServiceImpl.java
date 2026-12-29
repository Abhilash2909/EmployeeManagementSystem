package com.abhi.employment.service.impl;

import com.abhi.employment.exception.ConflictException;
import com.abhi.employment.dto.AccountDto;
import com.abhi.employment.dto.ApproveAccountRequestDto;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.entity.User;
import com.abhi.employment.enums.Role;
import com.abhi.employment.exception.ResourceNotFoundException;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.repository.UserRepository;
import com.abhi.employment.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AccountDto> getUnlinkedAccounts() {
        return userRepository.findUnlinkedAccounts().stream()
                .map(user -> AccountDto.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .role(user.getRole())
                        .pending(user.isPendingApproval())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void approveAccount(Long accountId, ApproveAccountRequestDto request) {
        User user = findAccount(accountId);
        boolean disabled = !user.isEnabled() && !user.isPendingApproval();
        if (disabled || user.getRole() == Role.ROLE_ADMIN || user.getEmployee() != null) {
            throw new ConflictException("This account cannot be approved");
        }
        if (request.getRole() == Role.ROLE_ADMIN) {
            throw new ConflictException("Approval cannot grant administrator access");
        }
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee does not exist with the given id: " + request.getEmployeeId()));
        if (userRepository.existsByEmployeeId(employee.getId())) {
            throw new ConflictException("That employee already has an account");
        }

        user.setEmployee(employee);
        user.setRole(request.getRole());
        user.setEnabled(true);
        user.setPendingApproval(false);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void rejectAccount(Long accountId) {
        User user = findAccount(accountId);
        if (!user.isPendingApproval()) {
            throw new ConflictException("Only accounts waiting for approval can be rejected");
        }
        userRepository.delete(user);
    }

    private User findAccount(Long accountId) {
        return userRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Account does not exist with the given id: " + accountId));
    }
}

package com.abhi.employment.service;

import com.abhi.employment.dto.AccountDto;
import com.abhi.employment.dto.ApproveAccountRequestDto;

import java.util.List;

public interface AccountService {

    List<AccountDto> getUnlinkedAccounts();

    void approveAccount(Long accountId, ApproveAccountRequestDto request);

    void rejectAccount(Long accountId);
}

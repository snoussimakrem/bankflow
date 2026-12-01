package com.bankflow.service;
import com.bankflow.model.AuditLog;import com.bankflow.repo.AuditRepository;import org.springframework.stereotype.Service;
@Service public class AuditService {private final AuditRepository repo;public AuditService(AuditRepository repo){this.repo=repo;} public void log(String actor,String action,String detail){AuditLog a=new AuditLog();a.actor=actor;a.action=action;a.detail=detail;repo.save(a);}}

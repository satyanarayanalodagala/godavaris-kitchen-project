package com.godavariskitchen.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.DailyExpense;

@Repository
public interface DailyExpenseRepository extends JpaRepository<DailyExpense, Long> {

    List<DailyExpense> findByExpenseDateOrderByCreatedAtDesc(LocalDate expenseDate);

    List<DailyExpense> findByExpenseDateBetweenOrderByExpenseDateDescCreatedAtDesc(LocalDate start, LocalDate end);
}
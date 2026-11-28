"""Composite condition types and stateless RuleEngine for rule-based flags."""

from abc import ABC, abstractmethod
from enum import Enum
import re
from typing import Collection, FrozenSet, Optional, Pattern, Sequence, Tuple

from evaluation_context import EvaluationContext


class Condition(ABC):
    """Composite condition node evaluated against an EvaluationContext."""

    @abstractmethod
    def is_met(self, context: Optional[EvaluationContext]) -> bool:
        """Return True if the context satisfies this condition, False otherwise."""


class StringOperator(Enum):
    EQUALS = "EQUALS"
    NOT_EQUALS = "NOT_EQUALS"
    IN = "IN"
    NOT_IN = "NOT_IN"
    MATCHES_REGEX = "MATCHES_REGEX"


class NumericOperator(Enum):
    EQUALS = "EQUALS"
    NOT_EQUALS = "NOT_EQUALS"
    GREATER_THAN = "GREATER_THAN"
    GREATER_THAN_OR_EQUAL = "GREATER_THAN_OR_EQUAL"
    LESS_THAN = "LESS_THAN"
    LESS_THAN_OR_EQUAL = "LESS_THAN_OR_EQUAL"


class LogicalOperator(Enum):
    AND = "AND"
    OR = "OR"
    NOT = "NOT"


class StringCondition(Condition):
    """Condition comparing a string attribute from EvaluationContext.

    Pre-compiles regex patterns and stores membership sets as frozenset so lookups
    run in O(1) average time for EQUALS/NOT_EQUALS/IN/NOT_IN and O(n) for regex.
    """

    def __init__(
        self,
        attribute_key: str,
        operator: StringOperator,
        target_value: Optional[str] = None,
        target_values: Optional[Collection[str]] = None,
    ) -> None:
        if not attribute_key:
            raise ValueError("attribute_key must be non-empty")
        self._attribute_key: str = attribute_key
        self._operator: StringOperator = operator
        self._target_value: Optional[str] = None
        self._target_values: FrozenSet[str] = frozenset()
        self._compiled_pattern: Optional[Pattern[str]] = None

        if operator in (StringOperator.IN, StringOperator.NOT_IN):
            if target_values is None:
                raise ValueError("target_values is required for IN / NOT_IN operators")
            self._target_values = frozenset(target_values)
        else:
            if target_value is None:
                raise ValueError("target_value is required for single-value operators")
            self._target_value = target_value
            if operator == StringOperator.MATCHES_REGEX:
                self._compiled_pattern = re.compile(target_value)

    def is_met(self, context: Optional[EvaluationContext]) -> bool:
        if context is None:
            return False
        actual = context.get_string(self._attribute_key)
        if actual is None:
            return False
        if self._operator == StringOperator.EQUALS:
            return actual == self._target_value
        if self._operator == StringOperator.NOT_EQUALS:
            return actual != self._target_value
        if self._operator == StringOperator.IN:
            return actual in self._target_values
        if self._operator == StringOperator.NOT_IN:
            return actual not in self._target_values
        if self._operator == StringOperator.MATCHES_REGEX:
            return (
                self._compiled_pattern is not None
                and self._compiled_pattern.fullmatch(actual) is not None
            )
        return False

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, StringCondition):
            return NotImplemented
        return (
            self._attribute_key == other._attribute_key
            and self._operator == other._operator
            and self._target_value == other._target_value
            and self._target_values == other._target_values
        )

    def __hash__(self) -> int:
        return hash((self._attribute_key, self._operator, self._target_value, self._target_values))


class NumericCondition(Condition):
    """Condition comparing a numeric attribute from EvaluationContext.

    Time Complexity: O(1). Space Complexity: O(1).
    """

    def __init__(
        self,
        attribute_key: str,
        operator: NumericOperator,
        target_value: float,
    ) -> None:
        if not attribute_key:
            raise ValueError("attribute_key must be non-empty")
        self._attribute_key: str = attribute_key
        self._operator: NumericOperator = operator
        self._target_value: float = float(target_value)

    def is_met(self, context: Optional[EvaluationContext]) -> bool:
        if context is None:
            return False
        actual = context.get_number(self._attribute_key)
        if actual is None:
            return False
        if self._operator == NumericOperator.EQUALS:
            return actual == self._target_value
        if self._operator == NumericOperator.NOT_EQUALS:
            return actual != self._target_value
        if self._operator == NumericOperator.GREATER_THAN:
            return actual > self._target_value
        if self._operator == NumericOperator.GREATER_THAN_OR_EQUAL:
            return actual >= self._target_value
        if self._operator == NumericOperator.LESS_THAN:
            return actual < self._target_value
        if self._operator == NumericOperator.LESS_THAN_OR_EQUAL:
            return actual <= self._target_value
        return False

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, NumericCondition):
            return NotImplemented
        return (
            self._attribute_key == other._attribute_key
            and self._operator == other._operator
            and self._target_value == other._target_value
        )

    def __hash__(self) -> int:
        return hash((self._attribute_key, self._operator, self._target_value))


class LogicalCondition(Condition):
    """Composite logical condition supporting short-circuit AND, OR, and unary NOT.

    Time Complexity: O(m) worst case across m child conditions, short-circuiting early.
    Space Complexity: O(d) recursion depth for nested condition trees.
    """

    def __init__(
        self,
        operator: LogicalOperator,
        conditions: Sequence[Condition],
    ) -> None:
        if not conditions:
            raise ValueError("LogicalCondition requires at least one child condition")
        if operator == LogicalOperator.NOT and len(conditions) != 1:
            raise ValueError("NOT operator requires exactly one child condition")
        self._operator: LogicalOperator = operator
        self._conditions: Tuple[Condition, ...] = tuple(conditions)

    @classmethod
    def and_all(cls, *conditions: Condition) -> "LogicalCondition":
        return cls(LogicalOperator.AND, conditions)

    @classmethod
    def or_any(cls, *conditions: Condition) -> "LogicalCondition":
        return cls(LogicalOperator.OR, conditions)

    @classmethod
    def negate(cls, condition: Condition) -> "LogicalCondition":
        return cls(LogicalOperator.NOT, (condition,))

    @property
    def operator(self) -> LogicalOperator:
        return self._operator

    @property
    def conditions(self) -> Tuple[Condition, ...]:
        return self._conditions

    def is_met(self, context: Optional[EvaluationContext]) -> bool:
        if self._operator == LogicalOperator.AND:
            return all(cond.is_met(context) for cond in self._conditions)
        if self._operator == LogicalOperator.OR:
            return any(cond.is_met(context) for cond in self._conditions)
        if self._operator == LogicalOperator.NOT:
            return not self._conditions[0].is_met(context)
        return False

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, LogicalCondition):
            return NotImplemented
        return self._operator == other._operator and self._conditions == other._conditions

    def __hash__(self) -> int:
        return hash((self._operator, self._conditions))


class RuleEngine:
    """Stateless evaluator for composite Condition trees.

    Time Complexity: O(n) in condition node count (short-circuited).
    Space Complexity: O(d) where d is the nesting depth.
    """

    def evaluate(
        self,
        root_condition: Optional[Condition],
        context: Optional[EvaluationContext],
    ) -> bool:
        if root_condition is None or context is None:
            return False
        return root_condition.is_met(context)

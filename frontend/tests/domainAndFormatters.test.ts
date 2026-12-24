import test from 'node:test';
import assert from 'node:assert/strict';
import { ORDER_TRANSITIONS, type OrderStatus } from '../src/types/domain.ts';
import { formatINR, formatINRCompact } from '../src/lib/formatters.ts';

test('ORDER_TRANSITIONS enforces all 11 order FSM states', () => {
  const allStatuses: OrderStatus[] = [
    'CREATED',
    'PENDING_PAYMENT',
    'PAYMENT_CONFIRMED',
    'PROCESSING',
    'READY_FOR_PICKUP',
    'SHIPPED',
    'DELIVERED',
    'CANCELLED',
    'RETURN_REQUESTED',
    'RETURNED',
    'REFUNDED',
  ];
  assert.equal(Object.keys(ORDER_TRANSITIONS).length, allStatuses.length);
  assert.ok(ORDER_TRANSITIONS.CREATED.includes('PENDING_PAYMENT'));
  assert.ok(ORDER_TRANSITIONS.SHIPPED.includes('DELIVERED'));
  assert.ok(!ORDER_TRANSITIONS.PENDING_PAYMENT.includes('SHIPPED'));
  assert.deepEqual(ORDER_TRANSITIONS.REFUNDED, []);
});

test('formatINR and formatINRCompact format Indian Rupee values cleanly', () => {
  assert.match(formatINR(125000), /1,25,000/);
  assert.equal(formatINRCompact(250_000), '₹ 2.50 L');
  assert.equal(formatINRCompact(15_000_000), '₹ 1.50 Cr');
});

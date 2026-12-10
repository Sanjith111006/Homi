import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { Checkbox } from './Checkbox';
import { QuantityStepper } from './QuantityStepper';

describe('Checkbox', () => {
  it('exposes its label and toggles', async () => {
    const onChange = vi.fn();
    render(<Checkbox checked={false} onChange={onChange} label="Wash clothes, due 8:00 PM" />);
    const box = screen.getByRole('checkbox', { name: 'Wash clothes, due 8:00 PM' });
    expect(box).not.toBeChecked();
    await userEvent.click(box);
    expect(onChange).toHaveBeenCalledWith(true);
  });

  it('does not change when locked', async () => {
    const onChange = vi.fn();
    render(<Checkbox checked={false} onChange={onChange} label="Hang clothes" locked lockedHint="Finish 'Wash' first" />);
    await userEvent.click(screen.getByRole('button', { name: /hang clothes, locked/i }));
    expect(onChange).not.toHaveBeenCalled();
  });
});

function Stepper() {
  const [v, setV] = useState(1);
  return <QuantityStepper value={v} onChange={setV} step={1} min={0} format={(n) => `${n} packets`} itemName="Milk" />;
}

describe('QuantityStepper', () => {
  it('steps up and down and stops at the minimum', async () => {
    render(<Stepper />);
    const group = () => screen.getByRole('group');
    await userEvent.click(screen.getByRole('button', { name: 'Increase milk' }));
    expect(group()).toHaveAccessibleName('Milk, 2 packets');
    await userEvent.click(screen.getByRole('button', { name: 'Decrease milk' }));
    await userEvent.click(screen.getByRole('button', { name: 'Decrease milk' }));
    expect(group()).toHaveAccessibleName('Milk, 0 packets');
    expect(screen.getByRole('button', { name: 'Decrease milk' })).toBeDisabled();
  });
});

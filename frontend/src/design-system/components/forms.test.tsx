import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { expectNoAxeViolations, renderUI } from '@/test/ui';
import { Autocomplete, NumberUnitField, PasswordField, SearchField, SelectField, TextAreaField, TextField, type AutocompleteOption } from '@/design-system';

describe('TextField (DESIGN §9.1)', () => {
  it('links the label, helper and error to the input', async () => {
    renderUI(<TextField label="Household name" helper="Shown to everyone in the home." error="Enter a name" />);
    const input = screen.getByRole('textbox', { name: 'Household name' });
    expect(input).toHaveAttribute('aria-invalid', 'true');
    expect(input).toHaveAccessibleDescription('Enter a name Shown to everyone in the home.');
    expect(screen.getByRole('alert')).toHaveTextContent('Enter a name');
    await expectNoAxeViolations();
  });

  it('marks optional fields instead of required ones', () => {
    renderUI(<TextField label="Notes" optional />);
    expect(screen.getByRole('textbox', { name: 'Notes (optional)' })).not.toHaveAttribute('aria-invalid');
  });

  it("keeps a caller's aria-describedby", () => {
    renderUI(
      <>
        <p id="rules">At least 8 characters</p>
        <TextField label="Code" helper="From the owner" aria-describedby="rules" />
      </>,
    );
    expect(screen.getByRole('textbox', { name: 'Code' })).toHaveAccessibleDescription('From the owner At least 8 characters');
  });

  it('forwards typing', async () => {
    const onChange = vi.fn();
    renderUI(<TextField label="Title" onChange={onChange} />);
    await userEvent.type(screen.getByRole('textbox', { name: 'Title' }), 'Laundry');
    expect(onChange).toHaveBeenCalledTimes(7);
  });
});

describe('PasswordField (DESIGN §9.1)', () => {
  it('shows and hides the password', async () => {
    renderUI(<PasswordField label="Password" defaultValue="homi1234" />);
    const input = screen.getByLabelText('Password', { selector: 'input' });
    expect(input).toHaveAttribute('type', 'password');
    const toggle = screen.getByRole('button', { name: 'Show password' });
    expect(toggle).toHaveAttribute('aria-pressed', 'false');
    await userEvent.click(toggle);
    expect(input).toHaveAttribute('type', 'text');
    expect(screen.getByRole('button', { name: 'Hide password' })).toHaveAttribute('aria-pressed', 'true');
    await expectNoAxeViolations();
  });
});

describe('TextAreaField and SelectField', () => {
  it('labels a textarea', async () => {
    renderUI(<TextAreaField label="Notes" optional helper="Up to 1000 characters." />);
    expect(screen.getByRole('textbox', { name: 'Notes (optional)' })).toHaveAccessibleDescription('Up to 1000 characters.');
    await expectNoAxeViolations();
  });

  it('labels a select and changes value', async () => {
    const onChange = vi.fn();
    renderUI(
      <SelectField
        label="Category"
        options={[
          { value: 'CLEANING', label: 'Cleaning' },
          { value: 'PLANTS', label: 'Plants' },
        ]}
        onChange={onChange}
      />,
    );
    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Category' }), 'Plants');
    expect(onChange).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });
});

describe('SearchField', () => {
  function Harness() {
    const [q, setQ] = useState('');
    return <SearchField label="Search pantry" value={q} onValueChange={setQ} />;
  }

  it('has a hidden label and a clear button once it has text', async () => {
    renderUI(<Harness />);
    const input = screen.getByRole('searchbox', { name: 'Search pantry' });
    expect(screen.queryByRole('button', { name: 'Clear search' })).toBeNull();
    await userEvent.type(input, 'milk');
    await userEvent.click(screen.getByRole('button', { name: 'Clear search' }));
    expect(input).toHaveValue('');
    await expectNoAxeViolations();
  });
});

describe('NumberUnitField (DESIGN §7.5)', () => {
  function Harness() {
    const [amount, setAmount] = useState('1');
    const [unit, setUnit] = useState('L');
    return (
      <NumberUnitField
        label="Quantity"
        amount={amount}
        onAmountChange={setAmount}
        unit={unit}
        onUnitChange={setUnit}
        units={[
          { value: 'L', label: 'litres' },
          { value: 'ML', label: 'ml' },
        ]}
      />
    );
  }

  it('labels both the number and the unit', async () => {
    renderUI(<Harness />);
    const amount = screen.getByLabelText('Quantity');
    await userEvent.clear(amount);
    await userEvent.type(amount, '2.5');
    expect(amount).toHaveValue('2.5');
    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Unit' }), 'ml');
    expect(screen.getByRole('combobox', { name: 'Unit' })).toHaveValue('ML');
    await expectNoAxeViolations();
  });
});

describe('Autocomplete (WAI-ARIA combobox)', () => {
  const ALL: AutocompleteOption[] = ['Milk', 'Millet', 'Mint', 'Mango', 'Mushroom', 'Mustard seeds', 'Moong dal'].map((label, i) => ({ id: String(i), label, meta: 'Dairy' }));

  function Harness({ onSelect = vi.fn(), onCreate = vi.fn() }: { onSelect?: (o: AutocompleteOption) => void; onCreate?: (t: string) => void }) {
    const [q, setQ] = useState('');
    const options = q ? ALL.filter((o) => o.label.toLowerCase().startsWith(q.toLowerCase())) : [];
    return <Autocomplete label="Item" query={q} onQueryChange={setQ} options={options} onSelect={onSelect} onCreate={onCreate} />;
  }

  it('shows at most six results plus the add option, and picks with the keyboard', async () => {
    const onSelect = vi.fn();
    renderUI(<Harness onSelect={onSelect} />);
    const input = screen.getByRole('combobox', { name: 'Item' });
    expect(input).toHaveAttribute('aria-expanded', 'false');
    await userEvent.type(input, 'm');
    expect(input).toHaveAttribute('aria-expanded', 'true');
    const list = screen.getByRole('listbox');
    expect(within(list).getAllByRole('option')).toHaveLength(7);
    expect(within(list).getByRole('option', { name: 'Add ‘m’ as new item' })).toBeInTheDocument();
    await userEvent.keyboard('{ArrowDown}{ArrowDown}');
    const active = input.getAttribute('aria-activedescendant');
    expect(active && document.getElementById(active)).toHaveTextContent('Millet');
    await userEvent.keyboard('{Enter}');
    expect(onSelect).toHaveBeenCalledWith(expect.objectContaining({ label: 'Millet' }));
    expect(input).toHaveAttribute('aria-expanded', 'false');
    await expectNoAxeViolations();
  });

  it('creates a new item and hides "Add" for an exact match', async () => {
    const onCreate = vi.fn();
    renderUI(<Harness onCreate={onCreate} />);
    const input = screen.getByRole('combobox', { name: 'Item' });
    await userEvent.type(input, 'milk');
    expect(screen.queryByRole('option', { name: /Add ‘milk’/ })).toBeNull();
    await userEvent.type(input, 'maid');
    await userEvent.click(screen.getByRole('option', { name: 'Add ‘milkmaid’ as new item' }));
    expect(onCreate).toHaveBeenCalledWith('milkmaid');
  });

  it('closes on Escape', async () => {
    renderUI(<Harness />);
    const input = screen.getByRole('combobox', { name: 'Item' });
    await userEvent.type(input, 'mi');
    await userEvent.keyboard('{Escape}');
    expect(input).toHaveAttribute('aria-expanded', 'false');
  });
});

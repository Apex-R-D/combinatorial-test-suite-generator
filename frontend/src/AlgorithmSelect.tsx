import { KeyboardEvent, useEffect, useMemo, useState } from "react";
import type { AlgorithmSummary } from "./types";

interface AlgorithmGroup {
  label: string;
  algorithms: AlgorithmSummary[];
}

const ALGORITHM_FAMILIES: Array<{ label: string; prefix: string }> = [
  { label: "Whale Optimization (WOA)", prefix: "woa" },
  { label: "Late Acceptance Hill Climbing (LAHC)", prefix: "lahc" },
  { label: "Cuckoo Search", prefix: "cuckoo" },
  { label: "Flower Pollination", prefix: "flower-pollination" },
  { label: "Jaya", prefix: "jaya" },
  { label: "Sine Cosine", prefix: "sine-cosine" },
  { label: "Aquila Optimizer (AO)", prefix: "ao" },
  { label: "Particle Swarm Optimization (PSO)", prefix: "pso" }
];

function isFamilyVariant(id: string, prefix: string): boolean {
  return id === prefix || id.startsWith(`${prefix}-`);
}

function groupAlgorithmsByFamily(algorithms: AlgorithmSummary[]): AlgorithmGroup[] {
  const claimed = new Set<string>();

  const groups: AlgorithmGroup[] = ALGORITHM_FAMILIES.map((family) => {
    const members = algorithms.filter((algorithm) => isFamilyVariant(algorithm.id, family.prefix));
    members.forEach((algorithm) => claimed.add(algorithm.id));
    return { label: family.label, algorithms: members };
  });

  groups.push({
    label: "Other Algorithms",
    algorithms: algorithms.filter((algorithm) => !claimed.has(algorithm.id))
  });

  return groups.filter((group) => group.algorithms.length > 0);
}

function matchesQuery(algorithm: AlgorithmSummary, query: string): boolean {
  const normalized = query.trim().toLowerCase();
  if (!normalized) {
    return true;
  }

  return (
    algorithm.name.toLowerCase().includes(normalized) ||
    algorithm.id.toLowerCase().includes(normalized) ||
    algorithm.description.toLowerCase().includes(normalized)
  );
}

interface AlgorithmSelectProps {
  algorithms: AlgorithmSummary[];
  value: string;
  onChange: (algorithmId: string) => void;
  disabled?: boolean;
}

export function AlgorithmSelect({ algorithms, value, onChange, disabled }: AlgorithmSelectProps) {
  const selected = algorithms.find((algorithm) => algorithm.id === value) ?? null;
  const [query, setQuery] = useState(selected?.name ?? "");
  const [isOpen, setIsOpen] = useState(false);
  const [highlightedId, setHighlightedId] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) {
      setQuery(selected?.name ?? "");
    }
  }, [isOpen, selected?.id, selected?.name]);

  const groups = useMemo(
    () => groupAlgorithmsByFamily(algorithms.filter((algorithm) => matchesQuery(algorithm, query))),
    [algorithms, query]
  );

  const flatIds = useMemo(() => groups.flatMap((group) => group.algorithms.map((algorithm) => algorithm.id)), [groups]);

  useEffect(() => {
    if (highlightedId && flatIds.includes(highlightedId)) {
      return;
    }
    setHighlightedId(flatIds[0] ?? null);
  }, [flatIds, highlightedId]);

  const selectOption = (algorithm: AlgorithmSummary) => {
    onChange(algorithm.id);
    setQuery(algorithm.name);
    setIsOpen(false);
  };

  const handleKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === "ArrowDown" || event.key === "ArrowUp") {
      event.preventDefault();
      if (!isOpen) {
        setIsOpen(true);
        return;
      }

      const currentIndex = highlightedId ? flatIds.indexOf(highlightedId) : -1;
      const delta = event.key === "ArrowDown" ? 1 : -1;
      const nextIndex = Math.min(Math.max(currentIndex + delta, 0), flatIds.length - 1);
      setHighlightedId(flatIds[nextIndex] ?? null);
      return;
    }

    if (event.key === "Enter") {
      event.preventDefault();
      const algorithm = algorithms.find((candidate) => candidate.id === highlightedId);
      if (algorithm) {
        selectOption(algorithm);
      }
      return;
    }

    if (event.key === "Escape") {
      setIsOpen(false);
      setQuery(selected?.name ?? "");
    }
  };

  const placeholder = disabled ? "Loading algorithms..." : "Search algorithms by name or description...";

  return (
    <div className="algorithm-combobox">
      <input
        type="text"
        role="combobox"
        aria-expanded={isOpen}
        aria-autocomplete="list"
        className="algorithm-combobox-input"
        value={query}
        disabled={disabled}
        placeholder={placeholder}
        onFocus={(event) => {
          setIsOpen(true);
          event.target.select();
        }}
        onBlur={() => {
          setIsOpen(false);
          setQuery(selected?.name ?? "");
        }}
        onChange={(event) => {
          setQuery(event.target.value);
          setIsOpen(true);
        }}
        onKeyDown={handleKeyDown}
      />

      {isOpen && !disabled ? (
        <div className="algorithm-combobox-panel" role="listbox">
          {groups.length === 0 ? (
            <div className="algorithm-combobox-empty">No algorithms match "{query}".</div>
          ) : (
            groups.map((group) => (
              <div className="algorithm-combobox-group" key={group.label}>
                <div className="algorithm-combobox-group-label">{group.label}</div>
                {group.algorithms.map((algorithm) => (
                  <button
                    key={algorithm.id}
                    type="button"
                    role="option"
                    aria-selected={algorithm.id === value}
                    className={[
                      "algorithm-combobox-option",
                      algorithm.id === highlightedId ? "is-highlighted" : "",
                      algorithm.id === value ? "is-selected" : ""
                    ]
                      .filter(Boolean)
                      .join(" ")}
                    onMouseDown={(event) => event.preventDefault()}
                    onMouseEnter={() => setHighlightedId(algorithm.id)}
                    onClick={() => selectOption(algorithm)}
                  >
                    {algorithm.name}
                  </button>
                ))}
              </div>
            ))
          )}
        </div>
      ) : null}
    </div>
  );
}

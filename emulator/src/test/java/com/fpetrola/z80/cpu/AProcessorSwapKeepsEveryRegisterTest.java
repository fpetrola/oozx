package com.fpetrola.z80.cpu;

import com.fpetrola.z80.registers.DefaultRegisterBankFactory;
import com.fpetrola.z80.registers.RegisterBank;
import com.fpetrola.z80.registers.RegisterName;
import com.fpetrola.z80.registers.UnrolledRegisterBank;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static com.fpetrola.z80.registers.RegisterName.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Changing processor half way takes the state across: every register, R's bit 7 included. */
class AProcessorSwapKeepsEveryRegisterTest {

  static Stream<Arguments> pairsAndR() {
    Supplier<RegisterBank> oop = () -> new DefaultRegisterBankFactory().createBank();
    Supplier<RegisterBank> generated = UnrolledRegisterBank::new;
    var banks = List.of(oop, generated);
    var names = List.of("oop", "generated");
    return Stream.of(0x0E, 0x8E, 0x7F, 0x80).flatMap(r ->
        Stream.of(0, 1).flatMap(i -> Stream.of(0, 1).map(j ->
            Arguments.of(names.get(i) + "->" + names.get(j) + "->" + names.get(i), banks.get(i), banks.get(j), r))));
  }

  @ParameterizedTest(name = "{0} R={3}")
  @MethodSource("pairsAndR")
  void everyRegisterSurvivesTheSwapAndTheWayBack(String name, Supplier<RegisterBank> from, Supplier<RegisterBank> to, int r) {
    State first = new State(null, from.get(), null);
    int v = 0x1234;
    for (RegisterName each : List.of(AF, BC, DE, HL, AFx, BCx, DEx, HLx, IX, IY, PC, SP, MEMPTR))
      first.getRegister(each).write(v += 0x1111);
    first.getRegister(I).write(0x3F);
    first.getRegister(R).write(r);
    first.setIntMode(State.InterruptionMode.IM2);
    first.setIff1(true);
    first.setIff2(false);

    State second = new State(null, to.get(), null);
    second.takeFrom(first);
    assertSame(first, second);

    State back = new State(null, from.get(), null);
    back.takeFrom(second);
    assertSame(first, back);
  }

  private static void assertSame(State expected, State actual) {
    for (RegisterName each : List.of(AF, BC, DE, HL, AFx, BCx, DEx, HLx, IX, IY, PC, SP, MEMPTR, I, R, IR))
      assertEquals(expected.getRegister(each).read(), actual.getRegister(each).read(), each.name());
    assertEquals(expected.getInterruptionMode(), actual.getInterruptionMode());
    assertEquals(expected.isIff1(), actual.isIff1());
    assertEquals(expected.isIff2(), actual.isIff2());
  }
}

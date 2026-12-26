package model.tests.media;

import com.fpetrola.emulation.helpers.snapshots.SnapshotFile;
import com.fpetrola.emulation.helpers.snapshots.SnapshotZ80;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TheOldReaderTakesTheContentTest {

  @Test
  void aZ80IsReadFromItsContentAlone() throws Exception {
    byte[] oldest = new byte[30 + 0xc000];
    oldest[6] = 0x34;
    oldest[7] = 0x12;
    SnapshotFile reader = new SnapshotZ80();
    assertEquals(0x1234, reader.load(oldest).getZ80State().getRegPC());
  }

  @Test
  void aFileThatIsNotThereCannotBeOpened() {
    assertEquals("OPEN_FILE_ERROR", org.junit.jupiter.api.Assertions.assertThrows(com.fpetrola.emulation.helpers.snapshots.SnapshotException.class,
        () -> new com.fpetrola.emulation.helpers.snapshots.SnapshotZ80().load(new java.io.File("no-such.z80"))).getMessage());
  }
}

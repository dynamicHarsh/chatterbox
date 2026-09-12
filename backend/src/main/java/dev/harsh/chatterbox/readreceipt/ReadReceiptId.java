package dev.harsh.chatterbox.readreceipt;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReadReceiptId implements Serializable {
    private Long userId;
    private Long roomId;
}

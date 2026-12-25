import XCTest
import Capacitor
import UserNotifications
@testable import LocalNotificationsPlugin

final class LocalNotificationsPluginTests: XCTestCase {
    private let plugin = LocalNotificationsPlugin()

    private func trigger(_ on: JSObject) throws -> UNCalendarNotificationTrigger {
        let trigger = try plugin.handleScheduledNotification(["on": on])
        return try XCTUnwrap(trigger as? UNCalendarNotificationTrigger)
    }

    func testOnHasNoTimeZoneByDefault() throws {
        XCTAssertNil(try trigger(["hour": 18, "minute": 30]).dateComponents.timeZone)
        XCTAssertNil(try trigger(["hour": 18, "minute": 30, "timeZone": NSNull()]).dateComponents.timeZone)
    }

    func testOnUsesTheGivenTimeZone() throws {
        for identifier in ["America/New_York", "Asia/Tokyo"] {
            let trigger = try trigger(["weekday": 5, "hour": 18, "minute": 30, "timeZone": identifier])
            XCTAssertTrue(trigger.repeats)

            var calendar = Calendar(identifier: .gregorian)
            calendar.timeZone = try XCTUnwrap(TimeZone(identifier: identifier))
            let next = calendar.dateComponents([.weekday, .hour, .minute], from: try XCTUnwrap(trigger.nextTriggerDate()))
            XCTAssertEqual(next.weekday, 5)
            XCTAssertEqual(next.hour, 18)
            XCTAssertEqual(next.minute, 30)
        }
    }

    func testOnRejectsAnInvalidTimeZone() {
        for value in ["Not/AZone", 5] as [JSValue] {
            XCTAssertThrowsError(try trigger(["hour": 18, "timeZone": value])) { error in
                XCTAssertEqual((error as? LocalNotificationsError)?.code, "OS-PLUG-LNOT-0019")
            }
        }
    }
}
